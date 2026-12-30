package aacluster;

import android.net.wifi.SoftApConfiguration;
import android.os.Bundle;
import android.os.IBinder;
import java.io.File;
import java.io.FileOutputStream;
import java.net.NetworkInterface;
import java.util.Properties;

/**
 * Runs as the adb shell and saves, in the app's own folder on the car, what an ordinary app cannot read: the car's
 * hotspot (name, password, channel, address) for wireless Android Auto, and its factory configuration. Nothing leaves
 * the car and the password is never printed.
 *   CLASSPATH=aac.dex:<the app's APK> app_process /system/bin aacluster.CarDetails <folder> <hotspot interface> <bluetooth address>
 */
public final class CarDetails {
    private static final int FACTORY_CONFIG = 0xe0006;

    public static void main(String[] args) {
        String out = "";
        try {
            out += " hotspot=" + hotspot(new File(args[0], "hotspot.properties"), args[1], args.length > 2 ? args[2] : "");
        } catch (Throwable t) {
            out += " hotspot=failed";
            t.printStackTrace();
        }
        try {
            out += " config=" + config(new File(args[0], "carconfig.properties"));
        } catch (Throwable t) {
            out += " config=failed";
            t.printStackTrace();
        }
        System.out.println("AAC_DETAILS:" + out);
        System.exit(0);
    }

    private static String hotspot(File file, String iface, String bluetooth) throws Exception {
        Object wifi = service("wifi", "android.net.wifi.IWifiManager$Stub");
        SoftApConfiguration c = (SoftApConfiguration) wifi.getClass().getMethod("getSoftApConfiguration").invoke(wifi);
        if (c == null || c.getSsid() == null) return "none";
        Properties p = new Properties();
        p.setProperty("ssid", c.getSsid());
        p.setProperty("password", c.getPassphrase() == null ? "" : c.getPassphrase());
        p.setProperty("channel", String.valueOf(SoftApConfiguration.class.getMethod("getChannel").invoke(c)));
        p.setProperty("iface", iface);
        if (bluetooth.matches("([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}")) p.setProperty("bluetooth", bluetooth);
        NetworkInterface n = NetworkInterface.getByName(iface);
        byte[] mac = n == null || !n.isUp() ? null : n.getHardwareAddress();
        if (mac != null) {
            StringBuilder s = new StringBuilder();
            for (byte b : mac) s.append(s.length() > 0 ? ":" : "").append(String.format("%02X", b));
            p.setProperty("bssid", s.toString());
        }
        save(p, file);
        return mac == null ? "off" : "ok"; // off: saved, but its address is only known while it is on
    }

    private static String config(File file) throws Exception {
        Object bus = service("com.desaysv.ivi.vds.vdev.service.VehicleDevice", "com.desaysv.ivi.vdb.IVDBus$Stub");
        Class<?> event = Class.forName("com.desaysv.ivi.vdb.event.VDEvent");
        Properties p = new Properties();
        for (String key : (Iterable<String>) Class.forName("com.carlosrpg.autosink.CarConfig").getMethod("keys").invoke(null)) {
            Bundle ask = new Bundle();
            ask.putString("type", key);
            Object answer = Class.forName("com.desaysv.ivi.vdb.IVDBus").getMethod("get", event)
                    .invoke(bus, event.getConstructor(int.class, Bundle.class).newInstance(FACTORY_CONFIG, ask));
            Bundle payload = answer == null ? null : (Bundle) event.getMethod("getPayload").invoke(answer);
            String value = payload == null ? null : payload.getString("value");
            if (value != null && !value.isEmpty()) p.setProperty(key, value);
        }
        if (p.isEmpty()) return "none";
        save(p, file);
        return String.valueOf(p.size());
    }

    private static Object service(String name, String stub) throws Exception {
        IBinder b = (IBinder) Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, name);
        if (b == null) throw new IllegalStateException("no service " + name);
        return Class.forName(stub).getMethod("asInterface", IBinder.class).invoke(null, b);
    }

    private static void save(Properties p, File file) throws Exception {
        file.getParentFile().mkdirs();
        try (FileOutputStream o = new FileOutputStream(file)) {
            p.store(o, null);
        }
    }
}

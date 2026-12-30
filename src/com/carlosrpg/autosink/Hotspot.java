package com.carlosrpg.autosink;

import android.content.Intent;
import android.os.SystemClock;
import android.util.Log;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;

/**
 * The car's own hotspot, for wireless Android Auto. Its name and password are closed to ordinary apps, so
 * the setup page saves them (docs/installer/CarDetails.java) to the app's folder on the car. Never reconfigured here,
 * only switched on: the car leaves it off after a restart.
 */
public final class Hotspot {
    private Hotspot() {}

    /** ssid, password, bssid, iface or bluetooth; null when not saved. */
    public static String get(String key) {
        return Saved.read("hotspot.properties").getProperty(key);
    }

    /**
     * Has the car switch its hotspot on, with the name and password it already has. Only the system may do it, but the
     * car's system bar and settings app do it for anyone who sends them this broadcast.
     */
    public static void open() {
        Log.i("AASinkCar", "hotspot off: asking the car to switch it on");
        Options.context().sendBroadcast(new Intent("com.desay.systemui.set_ap_status").putExtra("ap_status", true));
    }

    /** The car's address on the hotspot, read live; null when it is off. Just switched on, it gets the address a moment later. */
    public static String ip() {
        try {
            String iface = get("iface");
            NetworkInterface n = iface == null ? null : NetworkInterface.getByName(iface);
            if (n == null) return null;
            for (int tries = 0; tries < 20 && n != null && n.isUp(); tries++) {
                for (InetAddress a : Collections.list(n.getInetAddresses())) if (a instanceof Inet4Address) return a.getHostAddress();
                SystemClock.sleep(100);
                n = NetworkInterface.getByName(iface);
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}

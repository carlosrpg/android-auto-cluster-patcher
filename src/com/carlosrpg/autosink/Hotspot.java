package com.carlosrpg.autosink;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;

/**
 * The hotspot the car already runs, for wireless Android Auto. Its name and password are closed to ordinary apps, so
 * the setup page saves them (docs/installer/CarDetails.java) to the app's folder on the car. Never reconfigured here.
 */
public final class Hotspot {
    private Hotspot() {}

    /** ssid, password, bssid, iface or bluetooth; null when not saved. */
    public static String get(String key) {
        return Saved.read("hotspot.properties").getProperty(key);
    }

    /** The car's address on the hotspot, read live; null when it is off. */
    public static String ip() {
        try {
            String iface = get("iface");
            NetworkInterface n = iface == null ? null : NetworkInterface.getByName(iface);
            if (n == null) return null;
            for (InetAddress a : Collections.list(n.getInetAddresses())) if (a instanceof Inet4Address) return a.getHostAddress();
        } catch (Exception ignored) {
        }
        return null;
    }
}

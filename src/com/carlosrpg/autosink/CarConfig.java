package com.carlosrpg.autosink;

import android.os.Bundle;
import com.desaysv.ivi.vdb.client.VDBus;
import com.desaysv.ivi.vdb.event.VDEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Answers the receiver's factory configuration reads. The service behind them is closed to ordinary apps, and without
 * the model, screen, USB and wireless values the receiver takes the car for another one and turns both transports off.
 * The values come from carconfig.properties, which the setup page reads from the car; the defaults are a Jaecoo 7
 * PHEV's (firmware G7PH, SOP6).
 */
public final class CarConfig {
    private static final int FACTORY_CONFIG = 0xe0006;
    private static final Map<String, String> DEFAULTS = new HashMap<>();
    private static Properties saved;

    static {
        DEFAULTS.put("vehicle.persist.androidauto.certification.enabled", "0");
        DEFAULTS.put("vehicle.persist.project.configs", "0");
        DEFAULTS.put("vehicle.persist.project.ext.configs", "ad9c4cd9");
        DEFAULTS.put("vehicle.persist.project.ext.configs2", "3b010031");
        DEFAULTS.put("vehicle.persist.project.ext.configs3", "401c4c000a000802");
        DEFAULTS.put("vehicle.persist.project.ext.configs4", "00f3020808060005");
        DEFAULTS.put("vehicle.persist.project.ext.configs5", "0054800011800904");
        DEFAULTS.put("vehicle.persist.project.ext.configs6", "5130000402000000");
        DEFAULTS.put("vehicle.persist.project.ext.configs7", "000000000b120020000000c000000000070310020000000000000000000000000000000000000000000000000000000000000000000000000000000000000000");
        DEFAULTS.put("vehicle.persist.combo.config", "05090109000000000000010000060000000100000b1200000000000000000000");
        DEFAULTS.put("vehicle.persist.project.phonelink.configs", "000011110000000000000000");
        DEFAULTS.put("vehicle.persist.project.pn", "703002392AA");
        DEFAULTS.put("vehicle.persist.screen.ivi.type", "Chery-DS-13.2-SCREEN");
        DEFAULTS.put("vehicle.persist.screen.ipc.type", "Chery-DS-10.25-SCREEN");
        DEFAULTS.put("vehicle.persist.bt.ic.type", "Chery-CYPRESS-CY89459");
        DEFAULTS.put("vehicle.persist.wifi.certification.enabled", "0");
        DEFAULTS.put("vehicle.persist.carplay.certification.enabled", "0");
    }

    private CarConfig() {}

    /** What the setup page reads from the car. */
    public static Set<String> keys() {
        return DEFAULTS.keySet();
    }

    /** Stands in for VDBus.getOnce in the receiver's configuration classes. */
    public static VDEvent getOnce(VDBus bus, VDEvent ask) {
        Bundle payload = ask.getPayload();
        String value = payload == null ? null : value(payload.getString("type"));
        if (value == null) return bus.getOnce(ask);
        Bundle b = new Bundle();
        b.putString("value", value);
        return new VDEvent(FACTORY_CONFIG, b);
    }

    private static synchronized String value(String key) {
        if (key == null || !DEFAULTS.containsKey(key)) return null;
        if (saved == null) saved = Saved.read("carconfig.properties");
        String v = saved.getProperty(key, "");
        return v.isEmpty() ? DEFAULTS.get(key) : v;
    }
}

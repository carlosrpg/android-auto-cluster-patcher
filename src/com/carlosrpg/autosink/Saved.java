package com.carlosrpg.autosink;

import android.util.Log;
import java.io.FileInputStream;
import java.util.Properties;

/** Reads what the setup page saved to the app's own folder on the car. */
final class Saved {
    private static final String DIR = "/sdcard/Android/data/com.carlosrpg.autosink/files/";

    private Saved() {}

    static Properties read(String file) {
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream(DIR + file)) {
            p.load(in);
        } catch (Exception e) {
            Log.w("AASinkCar", file + " not readable: " + e);
        }
        return p;
    }
}

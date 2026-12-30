package com.carlosrpg.autosink;

import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.zip.ZipFile;

/** The manufacturer's Android Auto keys: never in this app, read from the car's own receiver, which stays in the firmware. */
public final class OemKey {
    private static final String STOCK = "/product/app/SVAndroidAuto/SVAndroidAuto.apk";

    private OemKey() {}

    /** The key whose text has this SHA-256; empty when the car's receiver does not have it. */
    public static String get(String sha256) {
        try {
            return find(STOCK, sha256);
        } catch (Exception e) {
            Log.e("AASinkCar", "no key from " + STOCK, e);
            return "";
        }
    }

    static String find(String apk, String sha256) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipFile zip = new ZipFile(apk); InputStream in = zip.getInputStream(zip.getEntry("classes.dex"))) {
            byte[] buffer = new byte[65536];
            for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
        }
        String dex = new String(out.toByteArray(), StandardCharsets.ISO_8859_1);
        for (int at = dex.indexOf("MIIE"); at >= 0; at = dex.indexOf("MIIE", at + 4)) { // a dex string ends with a zero byte
            String key = dex.substring(at, dex.indexOf('\0', at));
            StringBuilder hash = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.ISO_8859_1))) hash.append(String.format("%02x", b));
            if (hash.toString().equals(sha256)) return key;
        }
        throw new IllegalStateException("key not in the car's receiver");
    }
}

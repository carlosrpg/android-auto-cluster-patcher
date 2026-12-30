package com.carlosrpg.autosink;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** System properties the receiver writes for itself: only the system may set them, so they are kept in memory. */
public final class Props {
    private static final Map<String, String> VALUES = new ConcurrentHashMap<>();

    private Props() {}

    public static void set(String key, String value) {
        VALUES.put(key, value == null ? "" : value);
    }

    public static String get(String key, String fallback) {
        return VALUES.getOrDefault(key, fallback);
    }
}

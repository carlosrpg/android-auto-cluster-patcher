package com.carlosrpg.autosink;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Point;
import android.view.View;
import android.view.WindowManager;

/** The two choices made with the buttons over Android Auto's bottom bar, and the picture size that follows from them. */
public final class Options {
    private static Context context;
    /** Read once: the phone is told the picture size when it connects. */
    private static boolean fullScreen = true;

    private Options() {}

    /** First thing in the receiver's Application.onCreate. */
    public static void init(Context app) {
        context = app;
        fullScreen = prefs().getBoolean("fullscreen", true);
    }

    static Context context() {
        return context;
    }

    private static SharedPreferences prefs() {
        return context.getSharedPreferences("autosink", Context.MODE_PRIVATE);
    }

    static boolean clusterAllowed() {
        return prefs().getBoolean("cluster", true);
    }

    static void allowCluster(boolean allow) {
        prefs().edit().putBoolean("cluster", allow).apply();
    }

    static boolean fullScreen() {
        return fullScreen;
    }

    /** Written at once: the process is restarted right after. */
    static void saveFullScreen(boolean on) {
        prefs().edit().putBoolean("fullscreen", on).commit();
    }

    /** Height of the main picture: the whole screen, or what the car's bottom bar leaves free. */
    public static int height(int screen) {
        if (fullScreen) return screen;
        Point free = new Point();
        ((WindowManager) context.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getSize(free);
        return free.y > screen / 2 && free.y < screen ? free.y : screen;
    }

    /**
     * Rows of the 1080x1920, 720x1280 and 800x480 pictures the phone leaves empty; the receiver crops them. The stock
     * values fit 1440x1920. A lower screen needs more of them, so that nothing is stretched.
     */
    public static int[] margins(int[] stock) {
        Point full = new Point();
        ((WindowManager) context.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealSize(full);
        int height = height(full.y);
        if (height != full.y) {
            stock[0] = margin(1080, 1920, full.x, height);
            stock[1] = margin(720, 1280, full.x, height);
        }
        return stock;
    }

    /** Even, and a multiple of 4 so that each half is even too. */
    static int margin(int videoWidth, int videoHeight, int width, int height) {
        return Math.max(0, (videoHeight - Math.round((float) height * videoWidth / width)) / 4 * 4);
    }

    /** Android Auto hides the status bar; the car's bottom bar only in full screen. */
    public static int systemUi() {
        int flags = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_FULLSCREEN;
        return fullScreen ? flags | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION : flags;
    }
}

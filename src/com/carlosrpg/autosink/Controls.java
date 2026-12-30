package com.carlosrpg.autosink;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Process;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.PixelCopy;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.Toast;
import com.desaysv.auto.projection.MainActivity;
import com.desaysv.auto.projection.repository.remote.video.ClusterProjectionManager;

/**
 * Two buttons over the empty part of Android Auto's bottom bar, on the centre screen: Android Auto on the cluster or
 * not, and full screen or with the car's own bottom bar in view.
 */
public final class Controls {
    /**
     * Where the bar has room on the 1440 px wide screen (160 dpi): the cluster button after the app launcher, the full
     * screen one before the clock, clear of the count of notifications that shows there.
     */
    private static final int LEFT = 236, RIGHT = 208, BOTTOM = 30, SIZE = 84;
    /** The cluster was turned off with the button, not lost to another app. */
    static boolean turnedOff;
    private static Button cluster, full;

    private Controls() {}

    /** End of MainActivity.onCreate. */
    public static void attach(ViewGroup root) {
        Context c = root.getContext();
        cluster = new Button(c, true);
        full = new Button(c, false);
        cluster.setOnClickListener(v -> toggleCluster());
        full.setOnClickListener(v -> toggleFullScreen());
        root.addView(cluster, place(c, Gravity.LEFT, LEFT));
        root.addView(full, place(c, Gravity.RIGHT, RIGHT));
        refresh();
        for (int i = 0; i < root.getChildCount(); i++) {
            if (root.getChildAt(i) instanceof SurfaceView) followTheme((SurfaceView) root.getChildAt(i), cluster, full);
        }
    }

    /**
     * Keeps the drawings readable on the bar. The theme can be set on the phone, which does not tell the car, so the
     * colour comes from the picture itself: once a second, a tiny copy of it, looked at where each button is.
     */
    private static void followTheme(SurfaceView video, Button... buttons) {
        Bitmap small = Bitmap.createBitmap(96, 128, Bitmap.Config.ARGB_8888);
        Runnable look = new Runnable() {
            @Override
            public void run() {
                if (!video.isAttachedToWindow()) return; // this screen is gone
                video.postDelayed(this, 1000);
                if (!video.isShown() || !video.getHolder().getSurface().isValid()) return;
                try {
                    PixelCopy.request(video, small, result -> {
                        if (result == PixelCopy.SUCCESS) for (Button b : buttons) b.matchBackground(video, small);
                    }, video.getHandler());
                } catch (IllegalArgumentException e) {
                    // The surface went away between the check and the copy: the next turn looks again.
                }
            }
        };
        video.post(look);
    }

    private static FrameLayout.LayoutParams place(Context c, int side, int margin) {
        float dp = c.getResources().getDisplayMetrics().density;
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams((int) (SIZE * dp), (int) (SIZE * dp), Gravity.BOTTOM | side);
        p.leftMargin = p.rightMargin = (int) (margin * dp);
        p.bottomMargin = (int) (BOTTOM * dp);
        return p;
    }

    static void refresh() {
        if (cluster == null) return;
        cluster.invalidate();
        full.invalidate();
        cluster.setContentDescription(Options.clusterAllowed() ? "Android Auto no painel: ligado" : "Android Auto no painel: desligado");
        full.setContentDescription(Options.fullScreen() ? "Mostrar a barra do carro" : "Tela cheia");
    }

    private static void toggleCluster() {
        boolean on = !Options.clusterAllowed();
        Options.allowCluster(on);
        turnedOff = !on;
        refresh();
        say(on ? "Android Auto no painel" : "Painel liberado");
        ClusterProjectionManager.getInstance().controlClusterScreen(on, true);
    }

    /** The picture size is agreed when the phone connects, so the receiver starts again and the phone reconnects. */
    private static void toggleFullScreen() {
        Options.saveFullScreen(!Options.fullScreen());
        say("Reconectando o Android Auto…");
        Context c = Options.context();
        PendingIntent open = PendingIntent.getActivity(c, 0,
                new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_CANCEL_CURRENT);
        full.postDelayed(() -> {
            c.getSystemService(AlarmManager.class).setExact(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 1200, open);
            Process.killProcess(Process.myPid());
        }, 700);
    }

    private static void say(String text) {
        Toast.makeText(Options.context(), text, Toast.LENGTH_SHORT).show();
    }

    /** Only a drawing, no background, in a colour that stands out from what is behind it. */
    private static final class Button extends View {
        private static final int ON_LIGHT = 0xFF303134, ON_DARK = 0xFFE8EAED;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF();
        private final int[] here = new int[2], there = new int[2];
        private final boolean cluster;
        private boolean dark;

        Button(Context c, boolean cluster) {
            super(c);
            this.cluster = cluster;
            dark = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
        }

        void matchBackground(SurfaceView video, Bitmap picture) {
            getLocationInWindow(here);
            video.getLocationInWindow(there);
            int x = (here[0] + getWidth() / 2 - there[0]) * picture.getWidth() / Math.max(1, video.getWidth());
            int y = (here[1] + getHeight() / 2 - there[1]) * picture.getHeight() / Math.max(1, video.getHeight());
            if (x < 0 || y < 0 || x >= picture.getWidth() || y >= picture.getHeight()) return;
            boolean now = Color.luminance(picture.getPixel(x, y)) < 0.18f; // where black and white contrast equally
            if (now == dark) return;
            dark = now;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float s = getWidth() / 18f; // drawn on a 24x24 grid, of which the middle 18x18 is seen
            canvas.translate(-3 * s, -3 * s);
            boolean on = cluster ? Options.clusterAllowed() : !Options.fullScreen();
            paint.setColor(dark ? ON_DARK : ON_LIGHT);
            paint.setStrokeWidth(1.4f * s);
            if (cluster) { // a gauge, crossed out when the cluster is denied
                box.set(6 * s, 7 * s, 18 * s, 19 * s);
                canvas.drawArc(box, 160, 220, false, paint);
                canvas.drawLine(12 * s, 13 * s, 15 * s, 10 * s, paint);
                if (!on) canvas.drawLine(6.5f * s, 6 * s, 17.5f * s, 18 * s, paint);
            } else { // a screen, with a thick bar at its foot while the car's bar shows
                box.set(7 * s, 5.5f * s, 17 * s, 18.5f * s);
                canvas.drawRoundRect(box, 1.5f * s, 1.5f * s, paint);
                if (on) paint.setStrokeWidth(2.4f * s);
                canvas.drawLine(9.5f * s, 15.7f * s, 14.5f * s, 15.7f * s, paint);
            }
        }
    }
}

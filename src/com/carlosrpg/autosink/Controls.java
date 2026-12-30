package com.carlosrpg.autosink;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Process;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;
import com.desaysv.auto.projection.MainActivity;
import com.desaysv.auto.projection.repository.remote.video.ClusterProjectionManager;

/**
 * Two buttons over the empty part of Android Auto's bottom bar, on the centre screen: Android Auto on the cluster or
 * not, and full screen or with the car's own bottom bar in view.
 */
public final class Controls {
    /** Where the bar has room between its app launcher and the recent apps, on the 1440 px wide screen (160 dpi). */
    private static final int LEFT = 236, BOTTOM = 30, SIZE = 84, GAP = 20;
    /** The cluster was turned off with the button, not lost to another app. */
    static boolean turnedOff;
    private static LinearLayout bar;

    private Controls() {}

    /** End of MainActivity.onCreate. */
    public static void attach(ViewGroup root) {
        Context c = root.getContext();
        float dp = c.getResources().getDisplayMetrics().density;
        bar = new LinearLayout(c);
        Button cluster = new Button(c, true), full = new Button(c, false);
        cluster.setOnClickListener(v -> toggleCluster());
        full.setOnClickListener(v -> toggleFullScreen());
        int size = (int) (SIZE * dp);
        bar.addView(cluster, new LinearLayout.LayoutParams(size, size));
        LinearLayout.LayoutParams second = new LinearLayout.LayoutParams(size, size);
        second.leftMargin = (int) (GAP * dp);
        bar.addView(full, second);
        FrameLayout.LayoutParams place = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.LEFT);
        place.leftMargin = (int) (LEFT * dp);
        place.bottomMargin = (int) (BOTTOM * dp);
        root.addView(bar, place);
        refresh();
    }

    static void refresh() {
        if (bar == null) return;
        for (int i = 0; i < bar.getChildCount(); i++) bar.getChildAt(i).invalidate();
        bar.getChildAt(0).setContentDescription(Options.clusterAllowed() ? "Android Auto no painel: ligado" : "Android Auto no painel: desligado");
        bar.getChildAt(1).setContentDescription(Options.fullScreen() ? "Mostrar a barra do carro" : "Tela cheia");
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
        bar.postDelayed(() -> {
            c.getSystemService(AlarmManager.class).setExact(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 1200, open);
            Process.killProcess(Process.myPid());
        }, 700);
    }

    private static void say(String text) {
        Toast.makeText(Options.context(), text, Toast.LENGTH_SHORT).show();
    }

    private static final class Button extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF();
        private final boolean cluster;

        Button(Context c, boolean cluster) {
            super(c);
            this.cluster = cluster;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float s = getWidth() / 24f; // drawn on a 24x24 grid
            boolean on = cluster ? Options.clusterAllowed() : !Options.fullScreen();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(on ? 0xFF1A73E8 : 0xFF80868B);
            canvas.drawCircle(12 * s, 12 * s, 12 * s, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.4f * s);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(0xFFFFFFFF);
            if (cluster) { // a gauge
                box.set(6 * s, 7 * s, 18 * s, 19 * s);
                canvas.drawArc(box, 160, 220, false, paint);
                canvas.drawLine(12 * s, 13 * s, 15 * s, 10 * s, paint);
                if (!on) canvas.drawLine(6.5f * s, 6 * s, 17.5f * s, 18 * s, paint);
            } else { // a screen with the car's bar under it
                box.set(7 * s, 5.5f * s, 17 * s, 18.5f * s);
                canvas.drawRoundRect(box, 1.5f * s, 1.5f * s, paint);
                if (on) paint.setStrokeWidth(2.4f * s);
                canvas.drawLine(9.5f * s, 15.7f * s, 14.5f * s, 15.7f * s, paint);
            }
        }
    }
}

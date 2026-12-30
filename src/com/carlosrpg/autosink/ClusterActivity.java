package com.carlosrpg.autosink;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Bundle;
import android.os.PowerManager;
import android.view.Display;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import com.desaysv.auto.projection.repository.remote.video.ClusterProjectionRenderer;

/** The cluster picture: one surface for the receiver's own renderer. */
public final class ClusterActivity extends Activity implements SurfaceHolder.Callback {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        // The cluster has no touch: never take keys away from the centre screen.
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        SurfaceView surface = new SurfaceView(this);
        root.addView(surface, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        surface.getHolder().setFormat(PixelFormat.TRANSLUCENT);
        surface.getHolder().addCallback(this);
        ClusterProjectionRenderer renderer = ClusterProjectionRenderer.getInstance();
        renderer.setSurfaceView(surface, surface.getHolder());
        renderer.surfaceChanged(null, PixelFormat.RGB_565, 0, 0); // lays the surface out for the current picture
        ClusterScreen.opened(this);
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        ClusterProjectionRenderer.getInstance().notifySurfaceCreate(holder);
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {}

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        ClusterProjectionRenderer.getInstance().notifySurfaceDestroyed();
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Screens going off stop it too, and that is nobody taking the cluster.
        Display display = getWindowManager().getDefaultDisplay();
        boolean on = display.getState() == Display.STATE_ON && getSystemService(PowerManager.class).isInteractive();
        if (!isFinishing() && on) ClusterScreen.covered(this);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        ClusterScreen.closed(this);
    }
}

package com.desaysv.auto.projection.repository.remote.video;

import android.view.SurfaceHolder;
import android.view.SurfaceView;

/** Compile-only: the class is in the receiver. */
public class ClusterProjectionRenderer {
    public static ClusterProjectionRenderer getInstance() { return null; }
    public void setSurfaceView(SurfaceView view, SurfaceHolder holder) {}
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {}
    public void notifySurfaceCreate(SurfaceHolder holder) {}
    public void notifySurfaceDestroyed() {}
    public void stop() {}
}

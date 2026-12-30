package com.carlosrpg.autosink;

import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.Display;
import com.desaysv.auto.projection.J7ClusterSwitch;
import com.desaysv.auto.projection.repository.remote.video.ClusterProjectionManager;
import com.desaysv.auto.projection.repository.remote.video.ClusterProjectionRenderer;

/**
 * Android Auto's window on the instrument cluster, in place of the receiver's Presentation. A Presentation stays above
 * every app on its display; an activity is covered by whatever opens later, which is how this one learns that another
 * app took the cluster. It then gives the cluster up, and takes it again only when asked with the button (Controls).
 */
public final class ClusterScreen {
    private static final String TAG = "AASinkCar";
    private static ClusterScreen current;

    private final int display;
    private ClusterActivity activity;
    private boolean showing;

    public ClusterScreen(Display display) {
        this.display = display.getDisplayId();
        current = this;
    }

    /** Hook in ClusterProjectionManager.controlClusterScreen: true turns a request to show into one to stop. */
    public static boolean refuse(boolean show) {
        if (!show || Options.clusterAllowed()) return false;
        Log.i(TAG, "cluster not allowed");
        ClusterProjectionRenderer.getInstance().stop();
        return true;
    }

    public boolean isShowing() {
        return showing;
    }

    public void show() {
        if (showing) return;
        showing = true;
        Context app = Options.context();
        try {
            app.startActivity(new Intent(app, ClusterActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    ActivityOptions.makeBasic().setLaunchDisplayId(display).toBundle());
        } catch (Exception e) {
            showing = false;
            Log.w(TAG, "the cluster window did not open", e);
        }
    }

    /** The phone stopped, or the button turned the cluster off. */
    public void dismiss() {
        if (!showing) return;
        showing = false;
        if (activity != null) activity.finishAndRemoveTask();
        activity = null;
        if (Options.clusterAllowed() || Controls.turnedOff) J7ClusterSwitch.toCenter();
    }

    static void opened(ClusterActivity a) {
        if (current == null || !current.showing) { // turned off while it was opening
            a.finishAndRemoveTask();
            return;
        }
        current.activity = a;
        J7ClusterSwitch.toCluster(Options.context());
    }

    /** Another app opened over it: let it be. */
    static void covered(ClusterActivity a) {
        if (current == null || current.activity != a || !current.showing) return;
        Log.i(TAG, "another app took the cluster");
        Options.allowCluster(false);
        Controls.turnedOff = false;
        Controls.refresh();
        ClusterProjectionManager.getInstance().controlClusterScreen(false, true);
    }

    static void closed(ClusterActivity a) {
        if (current == null || current.activity != a) return;
        current.activity = null;
        current.showing = false;
    }
}

package com.carlosrpg.autosink;

import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;
import com.desaysv.ivi.extra.project.carinfo.proxy.CarInfoProxy;
import com.desaysv.ivi.vdb.IVDBusNotify;
import com.desaysv.ivi.vdb.client.VDBus;
import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.platform.f1;

/**
 * Speed, gear and parking brake for the phone. The receiver subscribes to them through services closed to ordinary
 * apps, so they are read from CarInfo twice a second and handed to its own handlers when they change. Read only.
 */
public final class Vehicle implements Runnable {
    private static final int READONLY_INFO = 327684, SPEED = 0, GEAR = 26, PARKING_BRAKE = 75;
    private static final int SPEED_EVENT = 519;
    private static Vehicle running;

    private final f1 receiver;
    private final IVDBusNotify notify;
    private final Handler handler;
    private Integer speed, gear, brake;

    private Vehicle(f1 receiver, IVDBusNotify notify) {
        this.receiver = receiver;
        this.notify = notify;
        HandlerThread thread = new HandlerThread("autosink-vehicle");
        thread.start();
        handler = new Handler(thread.getLooper());
    }

    public static synchronized void start(f1 receiver, IVDBusNotify notify) {
        if (running != null) return;
        running = new Vehicle(receiver, notify);
        running.handler.post(running);
    }

    @Override
    public void run() {
        try {
            if (CarInfoProxy.getInstance().isServiceConnnected()) poll();
        } catch (Throwable t) {
            Log.w("AASinkCar", "vehicle read failed", t);
        }
        handler.postDelayed(this, 500);
    }

    private void poll() throws Exception {
        Integer now = read(SPEED);
        if (now != null && !now.equals(speed)) {
            if (speed == null) Log.i("AASinkCar", "vehicle data answers");
            speed = now;
            Bundle b = new Bundle();
            b.putDoubleArray("DoubleVector", new double[] {now / 3.6}); // the car: km/h; the event and the phone: m/s
            receiver.e(new VDEvent(SPEED_EVENT, b));
        }
        now = read(GEAR);
        if (now != null && now >= 1 && now <= 4 && !now.equals(gear)) send(GEAR, gear = now);
        now = read(PARKING_BRAKE);
        if (now != null && !now.equals(brake)) send(PARKING_BRAKE, brake = now);
    }

    /**
     * Null when the car does not answer. CarInfoProxy.getItemValues answers 0 then, which would tell the phone that a
     * moving car is parked.
     */
    private static Integer read(int item) {
        Bundle b = new Bundle();
        b.putInt("CMD_ID", item);
        VDEvent answer = VDBus.getDefault().getOnce(new VDEvent(READONLY_INFO, b));
        Bundle payload = answer == null ? null : answer.getPayload();
        int[] value = payload == null ? null : payload.getIntArray("VALUE");
        return value == null || value.length != 1 ? null : value[0];
    }

    private void send(int item, int value) throws Exception {
        Bundle b = new Bundle();
        b.putInt("CMD_ID", item);
        b.putIntArray("VALUE", new int[] {value});
        notify.onVDBusNotify(new VDEvent(READONLY_INFO, b));
    }
}

package com.carlosrpg.autosink;

import android.os.IBinder;
import android.os.Parcel;
import android.util.Log;

/**
 * The car audio service's focus queries. Their CarAudioManager methods are hidden from ordinary apps, but the service
 * itself asks for no permission, so they are called over binder.
 */
public final class CarAudio {
    private static final int GET_CAR_SERVICE = 12, GET_EXT_AUDIO = 29, FOCUS_STATE = 10, TOP_SOURCE = 17;
    private static IBinder service;
    private static boolean logged;

    private CarAudio() {}

    /** 1 to 4: the source has focus; -1 to -3: it lost it; 0: none, or the query failed. */
    public static int focusState(int source) {
        return query(FOCUS_STATE, 0, source);
    }

    /** The source on top of the focus stack, 0 if unknown. */
    public static int topSource() {
        return query(TOP_SOURCE, 0);
    }

    private static synchronized int query(int code, int... args) {
        for (int attempt = 0; ; attempt++) {
            Parcel data = Parcel.obtain(), reply = Parcel.obtain();
            try {
                if (service == null || !service.isBinderAlive()) {
                    IBinder car = (IBinder) Class.forName("android.os.ServiceManager")
                            .getMethod("getService", String.class).invoke(null, "car_service");
                    IBinder audio = binder(car, "android.car.ICar", GET_CAR_SERVICE, "audio");
                    service = binder(audio, "android.car.media.ICarAudio", GET_EXT_AUDIO, null);
                }
                data.writeInterfaceToken("android.car.media.IExtCarAudio");
                for (int arg : args) data.writeInt(arg);
                if (!service.transact(code, data, reply, 0)) throw new IllegalStateException("unknown call " + code);
                reply.readException();
                int value = reply.readInt();
                if (!logged) Log.i("AASinkCar", "audio focus service answers: call " + code + " = " + value);
                logged = true;
                return value;
            } catch (Exception e) {
                service = null;
                if (attempt > 0) {
                    Log.w("AASinkCar", "audio focus query failed", e);
                    return 0;
                }
            } finally {
                data.recycle();
                reply.recycle();
            }
        }
    }

    private static IBinder binder(IBinder target, String token, int code, String arg) throws Exception {
        Parcel data = Parcel.obtain(), reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(token);
            if (arg != null) data.writeString(arg);
            target.transact(code, data, reply, 0);
            reply.readException();
            IBinder b = reply.readStrongBinder();
            if (b == null) throw new IllegalStateException("no binder from " + token);
            return b;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }
}

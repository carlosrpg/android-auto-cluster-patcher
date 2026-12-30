package com.carlosrpg.autosink;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.Log;

/** The phone behind a Bluetooth call. */
public final class Calls {
    private Calls() {}

    /**
     * BluetoothHeadsetClientCall.getDevice() is closed to ordinary apps: calling it ended the app on every call of the
     * phone, dictation over Bluetooth included. The phone is the first thing the call writes to a parcel. Never null.
     */
    public static BluetoothDevice device(Parcelable call) {
        Parcel parcel = Parcel.obtain();
        try {
            call.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            BluetoothDevice device = parcel.readParcelable(BluetoothDevice.class.getClassLoader());
            if (device != null) return device;
        } catch (RuntimeException e) {
            Log.w("AASinkCar", "phone of the call unknown", e);
        } finally {
            parcel.recycle();
        }
        return BluetoothAdapter.getDefaultAdapter().getRemoteDevice("00:00:00:00:00:00");
    }
}

package org.libsdl.app;

import android.hardware.Sensor;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;

/* JADX WARN: Classes with same name are omitted, all sources:
  assets/love-export/classes.dex
  classes4.dex
 */
/* JADX INFO: compiled from: r8-map-id-6cd64a52a628ea4ae09c38d7e8d95ea5138562ad37f84f18342d678648fa643c */
/* JADX INFO: loaded from: classes4.dex */
class SDLSensorManager {
    private static SDLSensorManager mManager = new SDLSensorManager();

    private synchronized void RegisterListener(SensorManager sensorManager, SensorEventListener sensorEventListener, Sensor sensor, int i) {
        sensorManager.registerListener(sensorEventListener, sensor, i, (Handler) null);
    }

    private synchronized void UnregisterListener(SensorManager sensorManager, SensorEventListener sensorEventListener, Sensor sensor) {
        sensorManager.unregisterListener(sensorEventListener, sensor);
    }

    public static void registerListener(SensorManager sensorManager, SensorEventListener sensorEventListener, Sensor sensor, int i) {
        mManager.RegisterListener(sensorManager, sensorEventListener, sensor, i);
    }

    public static void unregisterListener(SensorManager sensorManager, SensorEventListener sensorEventListener, Sensor sensor) {
        mManager.UnregisterListener(sensorManager, sensorEventListener, sensor);
    }
}
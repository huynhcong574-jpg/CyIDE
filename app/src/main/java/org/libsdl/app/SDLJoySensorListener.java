package org.libsdl.app;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;

/* JADX WARN: Classes with same name are omitted, all sources:
  assets/love-export/classes.dex
  classes4.dex
 */
/* JADX INFO: compiled from: r8-map-id-6cd64a52a628ea4ae09c38d7e8d95ea5138562ad37f84f18342d678648fa643c */
/* JADX INFO: loaded from: classes4.dex */
class SDLJoySensorListener implements SensorEventListener {
    int device_id;

    public SDLJoySensorListener(int i) {
        this.device_id = i;
    }

    @Override // android.hardware.SensorEventListener
    public void onSensorChanged(SensorEvent sensorEvent) {
        int i = this.device_id;
        int type = sensorEvent.sensor.getType();
        long j = sensorEvent.timestamp;
        float[] fArr = sensorEvent.values;
        SDLControllerManager.onNativeJoySensor(i, type, j, fArr[0], fArr[1], fArr[2]);
    }

    @Override // android.hardware.SensorEventListener
    public void onAccuracyChanged(Sensor sensor, int i) {
    }
}
package org.libsdl.app;

import android.os.Build;
import android.view.InputDevice;
import android.view.MotionEvent;

/* JADX WARN: Classes with same name are omitted, all sources:
  assets/love-export/classes.dex
  classes4.dex
 */
/* JADX INFO: compiled from: r8-map-id-6cd64a52a628ea4ae09c38d7e8d95ea5138562ad37f84f18342d678648fa643c */
/* JADX INFO: loaded from: classes4.dex */
public class SDLControllerManager {
    private static final String TAG = "SDLControllerManager";
    protected static SDLHapticHandler mHapticHandler;
    protected static SDLJoystickHandler mJoystickHandler;

    public static boolean handleJoystickMotionEvent(MotionEvent motionEvent) {
        return mJoystickHandler.handleMotionEvent(motionEvent);
    }

    public static void hapticRumble(int i, float f, float f2, int i2) {
        mHapticHandler.rumble(i, f, f2, i2);
    }

    public static void hapticRun(int i, float f, int i2) {
        mHapticHandler.run(i, f, i2);
    }

    public static void hapticStop(int i) {
        mHapticHandler.stop(i);
    }

    public static void initialize() {
        if (mJoystickHandler == null) {
            mJoystickHandler = new SDLJoystickHandler();
        }
        if (mHapticHandler == null) {
            if (Build.VERSION.SDK_INT >= 31) {
                mHapticHandler = new SDLHapticHandler_API31();
            } else {
                mHapticHandler = new SDLHapticHandler_API26();
            }
        }
    }

    public static boolean isDeviceSDLJoystick(int i) {
        InputDevice device = InputDevice.getDevice(i);
        if (device == null || i < 0) {
            return false;
        }
        int sources = device.getSources();
        return (sources & 16) != 0 || (sources & 513) == 513 || (sources & 1025) == 1025;
    }

    public static void joystickSetLED(int i, int i2, int i3, int i4) {
        mJoystickHandler.setLED(i, i2, i3, i4);
    }

    public static void joystickSetSensorsEnabled(int i, boolean z) {
        mJoystickHandler.setSensorsEnabled(i, z);
    }

    public static native void nativeAddHaptic(int i, String str);

    public static native void nativeAddJoystick(int i, String str, String str2, int i2, int i3, int i4, int i5, int i6, int i7, boolean z, boolean z2, boolean z3, boolean z4);

    public static native void nativeRemoveHaptic(int i);

    public static native void nativeRemoveJoystick(int i);

    public static native void nativeSetupJNI();

    public static native void onNativeHat(int i, int i2, int i3, int i4);

    public static native void onNativeJoy(int i, int i2, float f);

    public static native void onNativeJoySensor(int i, int i2, long j, float f, float f2, float f3);

    public static native boolean onNativePadDown(int i, int i2, int i3);

    public static native boolean onNativePadUp(int i, int i2, int i3);

    public static void pollHapticDevices() {
        mHapticHandler.pollHapticDevices();
    }

    public static void pollInputDevices() {
        mJoystickHandler.pollInputDevices();
    }
}
package org.libsdl.app;

import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;

/* JADX WARN: Classes with same name are omitted, all sources:
  assets/love-export/classes.dex
  classes4.dex
 */
/* JADX INFO: compiled from: r8-map-id-6cd64a52a628ea4ae09c38d7e8d95ea5138562ad37f84f18342d678648fa643c */
/* JADX INFO: loaded from: classes4.dex */
class SDLGenericMotionListener_API14 implements View.OnGenericMotionListener {
    protected static final int SDL_PEN_DEVICE_TYPE_DIRECT = 1;
    protected static final int SDL_PEN_DEVICE_TYPE_INDIRECT = 2;
    protected static final int SDL_PEN_DEVICE_TYPE_UNKNOWN = 0;

    public boolean checkRelativeEvent(MotionEvent motionEvent) {
        return inRelativeMode();
    }

    public float getEventX(MotionEvent motionEvent, int i) {
        return motionEvent.getX(i);
    }

    public float getEventY(MotionEvent motionEvent, int i) {
        return motionEvent.getY(i);
    }

    public int getPenDeviceType(InputDevice inputDevice) {
        return 0;
    }

    public boolean inRelativeMode() {
        return false;
    }

    @Override // android.view.View.OnGenericMotionListener
    public boolean onGenericMotion(View view, MotionEvent motionEvent) {
        if (motionEvent.getSource() == 16777232) {
            return SDLControllerManager.handleJoystickMotionEvent(motionEvent);
        }
        int actionMasked = motionEvent.getActionMasked();
        int pointerCount = motionEvent.getPointerCount();
        boolean z = false;
        for (int i = 0; i < pointerCount; i++) {
            int toolType = motionEvent.getToolType(i);
            if (toolType == 3) {
                if (actionMasked == 7) {
                    SDLActivity.onNativeMouse(0, actionMasked, getEventX(motionEvent, i), getEventY(motionEvent, i), checkRelativeEvent(motionEvent));
                } else if (actionMasked == 8) {
                    SDLActivity.onNativeMouse(0, actionMasked, motionEvent.getAxisValue(10, i), motionEvent.getAxisValue(9, i), false);
                }
                z = true;
            } else if ((toolType == 2 || toolType == 4) && (actionMasked == 7 || actionMasked == 9 || actionMasked == 10)) {
                float x = motionEvent.getX(i);
                float y = motionEvent.getY(i);
                float pressure = motionEvent.getPressure(i);
                float f = pressure <= 1.0f ? pressure : 1.0f;
                int buttonState = (motionEvent.getButtonState() >> 4) | (1 << (toolType == 2 ? 0 : 30));
                if ((motionEvent.getButtonState() & 4) != 0) {
                    buttonState |= 8;
                }
                SDLActivity.onNativePen(motionEvent.getPointerId(i), getPenDeviceType(motionEvent.getDevice()), buttonState, actionMasked, x, y, f);
                z = true;
            }
        }
        return z;
    }

    public boolean setRelativeMouseEnabled(boolean z) {
        return false;
    }

    public boolean supportsRelativeMouse() {
        return false;
    }

    public void reclaimRelativeMouseModeIfNeeded() {
    }
}
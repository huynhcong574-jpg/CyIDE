package org.libsdl.app;

import android.view.InputDevice;

/* JADX WARN: Classes with same name are omitted, all sources:
  assets/love-export/classes.dex
  classes4.dex
 */
/* JADX INFO: compiled from: r8-map-id-6cd64a52a628ea4ae09c38d7e8d95ea5138562ad37f84f18342d678648fa643c */
/* JADX INFO: loaded from: classes4.dex */
class SDLGenericMotionListener_API29 extends SDLGenericMotionListener_API26 {
    @Override // org.libsdl.app.SDLGenericMotionListener_API14
    public int getPenDeviceType(InputDevice inputDevice) {
        if (inputDevice == null) {
            return 0;
        }
        return inputDevice.isExternal() ? 2 : 1;
    }
}
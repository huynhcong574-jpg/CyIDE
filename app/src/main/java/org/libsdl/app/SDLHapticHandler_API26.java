package org.libsdl.app;

import android.os.VibrationEffect;

/* JADX WARN: Classes with same name are omitted, all sources:
  assets/love-export/classes.dex
  classes4.dex
 */
/* JADX INFO: compiled from: r8-map-id-6cd64a52a628ea4ae09c38d7e8d95ea5138562ad37f84f18342d678648fa643c */
/* JADX INFO: loaded from: classes4.dex */
class SDLHapticHandler_API26 extends SDLHapticHandler {
    @Override // org.libsdl.app.SDLHapticHandler
    public void run(int i, float f, int i2) {
        SDLHapticHandler.SDLHaptic haptic = getHaptic(i);
        if (haptic != null) {
            if (f == 0.0f) {
                stop(i);
                return;
            }
            int iRound = Math.round(f * 255.0f);
            if (iRound > 255) {
                iRound = 255;
            }
            if (iRound < 1) {
                stop(i);
                return;
            }
            try {
                haptic.vib.vibrate(VibrationEffect.createOneShot(i2, iRound));
            } catch (Exception unused) {
                haptic.vib.vibrate(i2);
            }
        }
    }
}
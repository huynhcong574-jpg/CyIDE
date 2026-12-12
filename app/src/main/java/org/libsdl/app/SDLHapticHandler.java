package org.libsdl.app;

import android.os.Vibrator;
import java.util.ArrayList;
import java.util.Iterator;

/* JADX WARN: Classes with same name are omitted, all sources:
  assets/love-export/classes.dex
  classes4.dex
 */
/* JADX INFO: compiled from: r8-map-id-6cd64a52a628ea4ae09c38d7e8d95ea5138562ad37f84f18342d678648fa643c */
/* JADX INFO: loaded from: classes4.dex */
class SDLHapticHandler {
    private final ArrayList<SDLHaptic> mHaptics = new ArrayList<>();

    /* JADX WARN: Classes with same name are omitted, all sources:
      assets/love-export/classes.dex
      classes4.dex
     */
    /* JADX INFO: compiled from: r8-map-id-6cd64a52a628ea4ae09c38d7e8d95ea5138562ad37f84f18342d678648fa643c */
    public static class SDLHaptic {
        int device_id;
        String name;
        Vibrator vib;
    }

    public synchronized SDLHaptic getHaptic(int i) {
        for (SDLHaptic sDLHaptic : this.mHaptics) {
            if (sDLHaptic.device_id == i) {
                return sDLHaptic;
            }
        }
        return null;
    }

    public synchronized void pollHapticDevices() {
        boolean zHasVibrator;
        try {
            Vibrator vibrator = (Vibrator) SDL.getContext().getSystemService("vibrator");
            if (vibrator != null) {
                zHasVibrator = vibrator.hasVibrator();
                if (zHasVibrator && getHaptic(999999) == null) {
                    SDLHaptic sDLHaptic = new SDLHaptic();
                    sDLHaptic.device_id = 999999;
                    sDLHaptic.name = "VIBRATOR_SERVICE";
                    sDLHaptic.vib = vibrator;
                    this.mHaptics.add(sDLHaptic);
                    SDLControllerManager.nativeAddHaptic(sDLHaptic.device_id, sDLHaptic.name);
                }
            } else {
                zHasVibrator = false;
            }
            Iterator<SDLHaptic> it = this.mHaptics.iterator();
            ArrayList arrayList = null;
            while (it.hasNext()) {
                int i = it.next().device_id;
                if (i != 999999 || !zHasVibrator) {
                    if (arrayList == null) {
                        arrayList = new ArrayList();
                    }
                    arrayList.add(Integer.valueOf(i));
                }
            }
            if (arrayList != null) {
                Iterator it2 = arrayList.iterator();
                while (it2.hasNext()) {
                    int iIntValue = ((Integer) it2.next()).intValue();
                    SDLControllerManager.nativeRemoveHaptic(iIntValue);
                    for (int i2 = 0; i2 < this.mHaptics.size(); i2++) {
                        if (this.mHaptics.get(i2).device_id == iIntValue) {
                            this.mHaptics.remove(i2);
                            break;
                        }
                    }
                }
            }
        } catch (Throwable th) {
            throw th;
        }
    }

    public void run(int i, float f, int i2) {
        SDLHaptic haptic = getHaptic(i);
        if (haptic != null) {
            haptic.vib.vibrate(i2);
        }
    }

    public void stop(int i) {
        SDLHaptic haptic = getHaptic(i);
        if (haptic != null) {
            haptic.vib.cancel();
        }
    }

    public void rumble(int i, float f, float f2, int i2) {
    }
}
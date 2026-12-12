package org.libsdl.app;

import android.app.Activity;
import android.content.Context;

/* JADX WARN: Classes with same name are omitted, all sources:
  assets/love-export/classes.dex
  classes4.dex
 */
/* JADX INFO: compiled from: r8-map-id-6cd64a52a628ea4ae09c38d7e8d95ea5138562ad37f84f18342d678648fa643c */
/* JADX INFO: loaded from: classes4.dex */
public class SDL {
    protected static Activity mContext;

    public static Activity getContext() {
        return mContext;
    }

    public static void initialize() {
        setContext(null);
        SDLActivity.initialize();
        SDLAudioManager.initialize();
        SDLControllerManager.initialize();
    }

    public static void loadLibrary(String str, Context context) {
        if (str == null) {
            throw new UnsatisfiedLinkError("No library name provided.");
        }
        try {
            Class<?> clsLoadClass = context.getClassLoader().loadClass("com.getkeepsafe.relinker.ReLinker");
            Class<?> clsLoadClass2 = context.getClassLoader().loadClass("com.getkeepsafe.relinker.ReLinker$LoadListener");
            Class<?> clsLoadClass3 = context.getClassLoader().loadClass("android.content.Context");
            Class<?> clsLoadClass4 = context.getClassLoader().loadClass("java.lang.String");
            Object objInvoke = clsLoadClass.getDeclaredMethod("force", null).invoke(null, null);
            objInvoke.getClass().getDeclaredMethod("loadLibrary", clsLoadClass3, clsLoadClass4, clsLoadClass4, clsLoadClass2).invoke(objInvoke, context, str, null, null);
        } catch (Throwable unused) {
            System.loadLibrary(str);
        }
    }

    public static void setContext(Activity activity) {
        SDLAudioManager.setContext(activity);
        mContext = activity;
    }

    public static void setupJNI() {
        SDLActivity.nativeSetupJNI();
        SDLAudioManager.nativeSetupJNI();
        SDLControllerManager.nativeSetupJNI();
    }

    public static void loadLibrary(String str) {
        loadLibrary(str, mContext);
    }
}
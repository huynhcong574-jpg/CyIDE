package org.love2d.android;

import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.res.AssetManager;
import android.graphics.Rect;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import java.lang.Process;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;
import android.view.DisplayCutout;
import android.view.WindowManager;
import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import org.libsdl.app.SDLActivity;

/* JADX WARN: Classes with same name are omitted, all sources:
  assets/love-export/classes.dex
  classes3.dex
 */
/* JADX INFO: compiled from: r8-map-id-6cd64a52a628ea4ae09c38d7e8d95ea5138562ad37f84f18342d678648fa643c */
/* JADX INFO: loaded from: classes3.dex */
public class GameActivity extends SDLActivity {
    public static final String EXTRA_SCREEN_ORIENTATION = "org.love2d.android.SCREEN_ORIENTATION";
    public static final int RECORD_AUDIO_REQUEST_CODE = 3;
    private static final String TAG = "GameActivity";
    public static String gamePath;
    private static Process logcatProcess;
    private static Thread logcatThread;
    private String[] args;
    private boolean isFused;
    protected boolean shortEdgesMode;
    protected Vibrator vibrator;
    protected final int[] recordAudioRequestDummy = new int[1];
    private Uri delayedUri = null;
    private int requestedOrientation = -1;

    static {
        try {
            System.loadLibrary("crashguard");
        } catch (Throwable th) {
            Log.w(TAG, "crashguard not available", th);
        }
    }

    private void flushLogs(ArrayList<String> arrayList) {
        synchronized (arrayList) {
            try {
                if (arrayList.isEmpty()) {
                    return;
                }
                ArrayList<String> arrayList2 = new ArrayList<>(arrayList);
                arrayList.clear();
                Intent intent = new Intent("com.rk.love.ACTION_LOG_LINE");
                intent.putStringArrayListExtra("lines", arrayList2);
                intent.putExtra("gamePath", gamePath);
                sendBroadcast(intent);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    private void handleIntent(Intent intent, boolean z) {
        Uri data = intent.getData();
        if (data == null) {
            return;
        }
        if (!z) {
            sendUriAsDroppedFile(data);
        } else if (this.isFused) {
            this.delayedUri = data;
        } else {
            processOpenGame(data);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startLogcatStreaming$0() {
        Process process;
        BufferedReader bufferedReader;
        ArrayList<String> arrayList;
        long jCurrentTimeMillis;
        try {
            try {
                int iMyPid = android.os.Process.myPid();
                Intent intent = new Intent("com.rk.love.ACTION_PID_MAP");
                intent.putExtra("pid", iMyPid);
                intent.putExtra("gamePath", gamePath);
                sendBroadcast(intent);
                try {
                    Runtime.getRuntime().exec(new String[]{"logcat", "-c"}).waitFor();
                    while (true) {
                        String line = bufferedReader.readLine();
                        if (line == null || Thread.currentThread().isInterrupted()) {
                            break;
                            break;
                        }
                        synchronized (arrayList) {
                            arrayList.add(line);
                        }
                        long jCurrentTimeMillis2 = System.currentTimeMillis();
                        if (jCurrentTimeMillis2 - jCurrentTimeMillis >= 200 || arrayList.size() >= 100) {
                            flushLogs(arrayList);
                            jCurrentTimeMillis = jCurrentTimeMillis2;
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Failed to clear logcat", e);
                }
                logcatProcess = Runtime.getRuntime().exec(new String[]{"logcat", "-v", "brief", "--pid", String.valueOf(iMyPid)});
                bufferedReader = new BufferedReader(new InputStreamReader(logcatProcess.getInputStream()));
                arrayList = new ArrayList<>();
                jCurrentTimeMillis = System.currentTimeMillis();
                flushLogs(arrayList);
                process = logcatProcess;
                if (process == null) {
                    return;
                }
            } catch (Exception e2) {
                e2.printStackTrace();
                process = logcatProcess;
                if (process == null) {
                    return;
                }
            }
            process.destroy();
            logcatProcess = null;
        } catch (Throwable th) {
            Process process2 = logcatProcess;
            if (process2 != null) {
                process2.destroy();
                logcatProcess = null;
            }
            throw th;
        }
    }

    private static native void nativeSetCrashLogPath(String str);

    private static native void nativeSetDefaultStreamValues(int i, int i2);

    private void notifyGameExited() {
        try {
            Intent intent = new Intent("com.rk.love.ACTION_GAME_EXITED");
            intent.setPackage(getPackageName());
            sendBroadcast(intent);
        } catch (Throwable th) {
            Log.w(TAG, "Could not announce the game exit", th);
        }
    }

    private void processOpenGame(Uri uri) {
        String scheme = uri.getScheme();
        String path = uri.getPath();
        if (scheme != null) {
            if (scheme.equals("content")) {
                this.args = new String[]{uri.toString()};
                gamePath = uri.toString();
            } else if (scheme.equals("file")) {
                this.args = new String[]{path};
                gamePath = path;
            }
        }
    }

    private void startLogcatStreaming() {
        stopLogcatStreaming();
        Thread thread = new Thread(this::lambda$startLogcatStreaming$0);
        logcatThread = thread;
        thread.start();
    }

    private void stopLogcatStreaming() {
        Thread thread = logcatThread;
        if (thread != null) {
            thread.interrupt();
            logcatThread = null;
        }
        Process process = logcatProcess;
        if (process != null) {
            process.destroy();
            logcatProcess = null;
        }
    }

    public String[] buildFileTree() {
        HashMap<String, Boolean> mapBuildFileTree = buildFileTree(getAssets(), "", new HashMap<>());
        ArrayList arrayList = new ArrayList();
        for (Map.Entry<String, Boolean> entry : mapBuildFileTree.entrySet()) {
            arrayList.add((entry.getValue().booleanValue() ? "d" : "f") + entry.getKey());
        }
        String[] strArr = new String[arrayList.size()];
        arrayList.toArray(strArr);
        return strArr;
    }

    @Override // org.libsdl.app.SDLActivity
    public String[] getArguments() {
        return this.args;
    }

    public int getAudioFreq() {
        String property;
        AudioManager audioManager = (AudioManager) getSystemService("audio");
        if (audioManager == null || (property = audioManager.getProperty("android.media.property.OUTPUT_SAMPLE_RATE")) == null) {
            return 44100;
        }
        try {
            int i = Integer.parseInt(property);
            if (i > 0) {
                return i;
            }
            return 44100;
        } catch (NumberFormatException unused) {
            return 44100;
        }
    }

    public int getAudioSMP() {
        String property;
        AudioManager audioManager = (AudioManager) getSystemService("audio");
        if (audioManager == null || (property = audioManager.getProperty("android.media.property.OUTPUT_FRAMES_PER_BUFFER")) == null) {
            return 256;
        }
        try {
            int i = Integer.parseInt(property);
            if (i > 0) {
                return i;
            }
            return 256;
        } catch (NumberFormatException unused) {
            return 256;
        }
    }

    public String getCRequirePath() {
        ApplicationInfo applicationInfo = getApplicationInfo();
        if (isNativeLibsExtracted()) {
            return applicationInfo.nativeLibraryDir + "/?.so";
        }
        return applicationInfo.sourceDir + "!/lib/" + Build.SUPPORTED_ABIS[0] + "/?.so";
    }

    public float getDPIScale() {
        return getResources().getDisplayMetrics().density;
    }

    public boolean getImmersiveMode() {
        return this.shortEdgesMode;
    }

    @Override // org.libsdl.app.SDLActivity
    public String[] getLibraries() {
        return new String[]{"c++_shared", "SDL3", "oboe", "openal", "luajit", "liblove", "love"};
    }

    @Override // org.libsdl.app.SDLActivity
    public String getMainSharedObject() {
        String[] libraries = getLibraries();
        return "lib" + libraries[libraries.length - 1] + ".so";
    }

    public Rect getSafeArea() {
        DisplayCutout displayCutout;
        if (Build.VERSION.SDK_INT < 28 || (displayCutout = getWindow().getDecorView().getRootWindowInsets().getDisplayCutout()) == null) {
            return null;
        }
        Rect rect = new Rect();
        rect.set(displayCutout.getSafeInsetLeft(), displayCutout.getSafeInsetTop(), displayCutout.getSafeInsetRight(), displayCutout.getSafeInsetBottom());
        return rect;
    }

    public boolean hasBackgroundMusic() {
        return ((AudioManager) getSystemService("audio")).isMusicActive();
    }

    public boolean hasEmbeddedGame() {
        InputStream inputStreamOpen;
        AssetManager assets = getAssets();
        try {
            try {
                inputStreamOpen = assets.open("main.lua");
            } catch (IOException unused) {
                return false;
            }
        } catch (IOException unused2) {
            inputStreamOpen = assets.open("game.love");
        }
        try {
            inputStreamOpen.close();
            return true;
        } catch (IOException unused3) {
            return true;
        }
    }

    public boolean hasRecordAudioPermission() {
        return checkSelfPermission("android.permission.RECORD_AUDIO") == 0;
    }

    public boolean isNativeLibsExtracted() {
        return (getApplicationInfo().flags & 268435456) != 0;
    }

    @Override // org.libsdl.app.SDLActivity, android.app.Activity
    public void onCreate(Bundle bundle) {
        Log.d(TAG, "started");
        this.requestedOrientation = getIntent().getIntExtra(EXTRA_SCREEN_ORIENTATION, -1);
        try {
            nativeSetCrashLogPath(getFilesDir().getAbsolutePath());
        } catch (Throwable th) {
            Log.w(TAG, "crashguard log path not set", th);
        }
        this.isFused = hasEmbeddedGame();
        this.args = new String[0];
        if (checkCallingOrSelfPermission("android.permission.VIBRATE") == 0) {
            this.vibrator = (Vibrator) getSystemService("vibrator");
        }
        Intent intent = getIntent();
        handleIntent(intent, true);
        startLogcatStreaming();
        intent.setData(null);
        super.onCreate(bundle);
        if (SDLActivity.mBrokenLibraries) {
            return;
        }
        nativeSetDefaultStreamValues(getAudioFreq(), getAudioSMP());
        if (Build.VERSION.SDK_INT >= 28) {
            getWindow().getAttributes().layoutInDisplayCutoutMode = 2;
            this.shortEdgesMode = false;
        }
        Uri uri = this.delayedUri;
        if (uri != null) {
            sendUriAsDroppedFile(uri);
            this.delayedUri = null;
        }
    }

    @Override // org.libsdl.app.SDLActivity, android.app.Activity
    public void onDestroy() {
        stopLogcatStreaming();
        if (this.vibrator != null) {
            Log.d(TAG, "Cancelling vibration");
            this.vibrator.cancel();
        }
        super.onDestroy();
        if (isFinishing()) {
            Log.d(TAG, "Activity is finishing, killing process");
            notifyGameExited();
            android.os.Process.killProcess(android.os.Process.myPid());
        }
    }

    @Override // android.app.Activity
    public void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent, false);
    }

    @Override // org.libsdl.app.SDLActivity, android.app.Activity
    public void onPause() {
        if (this.vibrator != null) {
            Log.d(TAG, "Cancelling vibration");
            this.vibrator.cancel();
        }
        super.onPause();
    }

    @Override // org.libsdl.app.SDLActivity, android.app.Activity
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        if (iArr.length > 0) {
            Log.d(TAG, "Received a request permission result");
            if (i != 3) {
                super.onRequestPermissionsResult(i, strArr, iArr);
                return;
            }
            if (iArr[0] == 0) {
                Log.d(TAG, "Mic permission granted");
            } else {
                Log.d(TAG, "Did not get mic permission.");
            }
            Log.d(TAG, "Unlocking LÖVE thread");
            synchronized (this.recordAudioRequestDummy) {
                int[] iArr2 = this.recordAudioRequestDummy;
                iArr2[0] = iArr[0];
                iArr2.notify();
            }
        }
    }

    public void requestRecordAudioPermission() {
        if (checkSelfPermission("android.permission.RECORD_AUDIO") == 0) {
            return;
        }
        Log.d(TAG, "Requesting mic permission and locking LÖVE thread until we have an answer.");
        requestPermissions(new String[]{"android.permission.RECORD_AUDIO"}, 3);
        synchronized (this.recordAudioRequestDummy) {
            try {
                this.recordAudioRequestDummy.wait();
            } catch (InterruptedException e) {
                Log.d(TAG, "requesting mic permission", e);
            }
        }
    }

    public void sendUriAsDroppedFile(Uri uri) {
        SDLActivity.onNativeDropFile(uri.toString());
    }

    public void setImmersiveMode(boolean z) {
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams attributes = getWindow().getAttributes();
            if (z) {
                attributes.layoutInDisplayCutoutMode = 1;
            } else {
                attributes.layoutInDisplayCutoutMode = 2;
            }
        }
        this.shortEdgesMode = z;
    }

    @Override // org.libsdl.app.SDLActivity
    public void setOrientationBis(int i, int i2, boolean z, String str) {
        if (this.requestedOrientation == -1) {
            super.setOrientationBis(i, i2, z, str);
            return;
        }
        Log.v(TAG, "setOrientation() honouring the launch request orientation=" + this.requestedOrientation);
        SDLActivity.mSingleton.setRequestedOrientation(this.requestedOrientation);
    }

    public void vibrate(double d) {
        if (this.vibrator != null) {
            this.vibrator.vibrate(VibrationEffect.createOneShot((long) (d * 1000.0d), -1));
        }
    }

    /* JADX WARN: Code duplicated, block: B:16:0x0039  */
    /* JADX WARN: Code duplicated, block: B:18:0x003e  */
    /* JADX WARN: Code duplicated, block: B:20:0x0041 A[LOOP:0: B:19:0x003f->B:20:0x0041, LOOP_END] */
    /* JADX WARN: Instruction removed from duplicated block: B:18:0x003e, please report this as an issue */
    private HashMap<String, Boolean> buildFileTree(AssetManager assetManager, String str, HashMap<String, Boolean> map) {
        String[] list;
        Boolean bool;
        String strI = str.endsWith("/") ? str.substring(0, str.length() - 1) : str;
        try {
            try {
                assetManager.open(strI).close();
                map.put(strI, Boolean.FALSE);
                return map;
            } catch (IOException e) {
                Log.e(TAG, strI, e);
                list = null;
                bool = Boolean.TRUE;
                map.put(str, bool);
                if (!strI.equals(str)) {
                    map.put(strI, bool);
                }
                if (list != null) {
                    for (String str2 : list) {
                        buildFileTree(assetManager, str + str2 + "/", map);
                    }
                }
                return map;
            }
        } catch (FileNotFoundException unused) {
            list = assetManager.list(strI);
            bool = Boolean.TRUE;
            map.put(str, bool);
            if (!strI.equals(str)) {
                map.put(strI, bool);
            }
            if (list != null) {
                for (String str2 : list) {
                    buildFileTree(assetManager, str + str2 + "/", map);
                }
            }
            return map;
        } catch (IOException e2) {
            Log.e(TAG, str, e2);
            return map;
        }
    }
}
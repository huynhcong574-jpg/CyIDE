package com.termux.terminal;

import android.os.Handler;
import android.os.Message;
import com.caverock.androidsvg.SVGParser;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

/* JADX INFO: compiled from: r8-map-id-6cd64a52a628ea4ae09c38d7e8d95ea5138562ad37f84f18342d678648fa643c */
/* JADX INFO: loaded from: classes3.dex */
public final class TerminalSession extends TerminalOutput {

    /* JADX INFO: renamed from: com.termux.terminal.TerminalSession$1, reason: invalid class name */
    /* JADX INFO: compiled from: r8-map-id-6cd64a52a628ea4ae09c38d7e8d95ea5138562ad37f84f18342d678648fa643c */
    class AnonymousClass1 extends Thread {
        @Override // java.lang.Thread, java.lang.Runnable
        public final void run() {
            try {
                FileInputStream fileInputStream = new FileInputStream((FileDescriptor) null);
                try {
                    if (fileInputStream.read(new byte[SVGParser.ENTITY_WATCH_BUFFER_SIZE]) != -1) {
                        throw null;
                    }
                    fileInputStream.close();
                } catch (Throwable th) {
                    try {
                        fileInputStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            } catch (Exception unused) {
            }
        }
    }

    /* JADX INFO: renamed from: com.termux.terminal.TerminalSession$2, reason: invalid class name */
    /* JADX INFO: compiled from: r8-map-id-6cd64a52a628ea4ae09c38d7e8d95ea5138562ad37f84f18342d678648fa643c */
    /* JADX INFO: loaded from: classes4.dex */
    class AnonymousClass2 extends Thread {
        @Override // java.lang.Thread, java.lang.Runnable
        public final void run() {
            try {
                FileOutputStream fileOutputStream = new FileOutputStream((FileDescriptor) null);
                try {
                    throw null;
                } catch (Throwable th) {
                    try {
                        fileOutputStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            } catch (IOException unused) {
            }
        }
    }

    /* JADX INFO: renamed from: com.termux.terminal.TerminalSession$3, reason: invalid class name */
    /* JADX INFO: compiled from: r8-map-id-6cd64a52a628ea4ae09c38d7e8d95ea5138562ad37f84f18342d678648fa643c */
    class AnonymousClass3 extends Thread {
        @Override // java.lang.Thread, java.lang.Runnable
        public final void run() {
            throw null;
        }
    }

    /* JADX INFO: compiled from: r8-map-id-6cd64a52a628ea4ae09c38d7e8d95ea5138562ad37f84f18342d678648fa643c */
    public class MainThreadHandler extends Handler {
        @Override // android.os.Handler
        public final void handleMessage(Message message) {
            throw null;
        }
    }
}
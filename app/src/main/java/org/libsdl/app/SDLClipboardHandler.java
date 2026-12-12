package org.libsdl.app;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.Build;

/* JADX WARN: Classes with same name are omitted, all sources:
  assets/love-export/classes.dex
  classes4.dex
 */
/* JADX INFO: compiled from: r8-map-id-6cd64a52a628ea4ae09c38d7e8d95ea5138562ad37f84f18342d678648fa643c */
/* JADX INFO: loaded from: classes4.dex */
class SDLClipboardHandler implements ClipboardManager.OnPrimaryClipChangedListener {
    protected ClipboardManager mClipMgr;

    public SDLClipboardHandler() {
        ClipboardManager clipboardManager = (ClipboardManager) SDL.getContext().getSystemService("clipboard");
        this.mClipMgr = clipboardManager;
        clipboardManager.addPrimaryClipChangedListener(this);
    }

    public String clipboardGetText() {
        ClipData.Item itemAt;
        CharSequence text;
        ClipData primaryClip = this.mClipMgr.getPrimaryClip();
        if (primaryClip == null || (itemAt = primaryClip.getItemAt(0)) == null || (text = itemAt.getText()) == null) {
            return null;
        }
        return text.toString();
    }

    public boolean clipboardHasText() {
        int i = Build.VERSION.SDK_INT;
        ClipboardManager clipboardManager = this.mClipMgr;
        return i >= 28 ? clipboardManager.hasPrimaryClip() : clipboardManager.hasText();
    }

    public void clipboardSetText(String str) {
        this.mClipMgr.removePrimaryClipChangedListener(this);
        if (!str.isEmpty()) {
            this.mClipMgr.setPrimaryClip(ClipData.newPlainText(null, str));
        } else if (Build.VERSION.SDK_INT >= 28) {
            this.mClipMgr.clearPrimaryClip();
        } else {
            this.mClipMgr.setPrimaryClip(ClipData.newPlainText(null, ""));
        }
        this.mClipMgr.addPrimaryClipChangedListener(this);
    }

    @Override // android.content.ClipboardManager.OnPrimaryClipChangedListener
    public void onPrimaryClipChanged() {
        SDLActivity.onNativeClipboardChanged();
    }
}
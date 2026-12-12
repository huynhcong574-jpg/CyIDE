package org.libsdl.app;

import android.hardware.usb.UsbDevice;

/* JADX WARN: Classes with same name are omitted, all sources:
  assets/love-export/classes.dex
  classes4.dex
 */
/* JADX INFO: compiled from: r8-map-id-6cd64a52a628ea4ae09c38d7e8d95ea5138562ad37f84f18342d678648fa643c */
/* JADX INFO: loaded from: classes4.dex */
interface HIDDevice {
    void close();

    UsbDevice getDevice();

    int getId();

    String getManufacturerName();

    int getProductId();

    String getProductName();

    String getSerialNumber();

    int getVendorId();

    int getVersion();

    boolean open();

    boolean readReport(byte[] bArr, boolean z);

    void setFrozen(boolean z);

    void shutdown();

    int writeReport(byte[] bArr, boolean z);
}
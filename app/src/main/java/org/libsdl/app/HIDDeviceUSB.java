package org.libsdl.app;

import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbEndpoint;
import android.hardware.usb.UsbInterface;
import android.util.Log;
import io.github.rosemoe.sora.text.Content;
import java.util.Arrays;
import java.util.Locale;

/* JADX WARN: Classes with same name are omitted, all sources:
  assets/love-export/classes.dex
  classes4.dex
 */
/* JADX INFO: compiled from: r8-map-id-6cd64a52a628ea4ae09c38d7e8d95ea5138562ad37f84f18342d678648fa643c */
/* JADX INFO: loaded from: classes4.dex */
class HIDDeviceUSB implements HIDDevice {
    private static final String TAG = "hidapi";
    protected UsbDeviceConnection mConnection;
    protected UsbDevice mDevice;
    protected int mDeviceId;
    protected boolean mFrozen;
    protected UsbEndpoint mInputEndpoint;
    protected InputThread mInputThread;
    protected int mInterface;
    protected int mInterfaceIndex;
    protected HIDDeviceManager mManager;
    protected UsbEndpoint mOutputEndpoint;
    protected boolean mRunning = false;
    protected boolean mClaimed = false;

    /* JADX WARN: Classes with same name are omitted, all sources:
      assets/love-export/classes.dex
      classes4.dex
     */
    /* JADX INFO: compiled from: r8-map-id-6cd64a52a628ea4ae09c38d7e8d95ea5138562ad37f84f18342d678648fa643c */
    public class InputThread extends Thread {
        public InputThread() {
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            int maxPacketSize = HIDDeviceUSB.this.mInputEndpoint.getMaxPacketSize();
            byte[] bArr = new byte[maxPacketSize];
            while (true) {
                HIDDeviceUSB hIDDeviceUSB = HIDDeviceUSB.this;
                if (!hIDDeviceUSB.mRunning) {
                    return;
                }
                try {
                    int iBulkTransfer = hIDDeviceUSB.mConnection.bulkTransfer(hIDDeviceUSB.mInputEndpoint, bArr, maxPacketSize, Content.DEFAULT_LIST_CAPACITY);
                    if (iBulkTransfer > 0) {
                        byte[] bArrCopyOfRange = iBulkTransfer == maxPacketSize ? bArr : Arrays.copyOfRange(bArr, 0, iBulkTransfer);
                        HIDDeviceUSB hIDDeviceUSB2 = HIDDeviceUSB.this;
                        if (!hIDDeviceUSB2.mFrozen) {
                            hIDDeviceUSB2.mManager.HIDDeviceInputReport(hIDDeviceUSB2.mDeviceId, bArrCopyOfRange);
                        }
                    }
                } catch (Exception e) {
                    Log.v(HIDDeviceUSB.TAG, "Exception in UsbDeviceConnection bulktransfer: " + e);
                    return;
                }
            }
        }
    }

    public HIDDeviceUSB(HIDDeviceManager hIDDeviceManager, UsbDevice usbDevice, int i) {
        this.mManager = hIDDeviceManager;
        this.mDevice = usbDevice;
        this.mInterfaceIndex = i;
        this.mInterface = usbDevice.getInterface(i).getId();
        this.mDeviceId = hIDDeviceManager.getDeviceIDForIdentifier(getIdentifier());
    }

    @Override // org.libsdl.app.HIDDevice
    public void close() {
        this.mRunning = false;
        if (this.mInputThread != null) {
            while (this.mInputThread.isAlive()) {
                this.mInputThread.interrupt();
                try {
                    this.mInputThread.join();
                } catch (InterruptedException unused) {
                }
            }
            this.mInputThread = null;
        }
        if (this.mConnection != null) {
            if (this.mClaimed) {
                this.mConnection.releaseInterface(this.mDevice.getInterface(this.mInterfaceIndex));
            }
            this.mConnection.close();
            this.mConnection = null;
            this.mClaimed = false;
        }
    }

    @Override // org.libsdl.app.HIDDevice
    public UsbDevice getDevice() {
        return this.mDevice;
    }

    public String getDeviceName() {
        return getManufacturerName() + " " + getProductName() + "(0x" + String.format("%x", Integer.valueOf(getVendorId())) + "/0x" + String.format("%x", Integer.valueOf(getProductId())) + ")";
    }

    @Override // org.libsdl.app.HIDDevice
    public int getId() {
        return this.mDeviceId;
    }

    public String getIdentifier() {
        return String.format(Locale.ENGLISH, "%s/%x/%x/%d", this.mDevice.getDeviceName(), Integer.valueOf(this.mDevice.getVendorId()), Integer.valueOf(this.mDevice.getProductId()), Integer.valueOf(this.mInterfaceIndex));
    }

    @Override // org.libsdl.app.HIDDevice
    public String getManufacturerName() {
        String manufacturerName = this.mDevice.getManufacturerName();
        return manufacturerName == null ? String.format("%x", Integer.valueOf(getVendorId())) : manufacturerName;
    }

    @Override // org.libsdl.app.HIDDevice
    public int getProductId() {
        return this.mDevice.getProductId();
    }

    @Override // org.libsdl.app.HIDDevice
    public String getProductName() {
        String productName = this.mDevice.getProductName();
        return productName == null ? String.format("%x", Integer.valueOf(getProductId())) : productName;
    }

    @Override // org.libsdl.app.HIDDevice
    public String getSerialNumber() {
        String serialNumber;
        try {
            serialNumber = this.mDevice.getSerialNumber();
        } catch (SecurityException unused) {
            serialNumber = null;
        }
        return serialNumber == null ? "" : serialNumber;
    }

    @Override // org.libsdl.app.HIDDevice
    public int getVendorId() {
        return this.mDevice.getVendorId();
    }

    @Override // org.libsdl.app.HIDDevice
    public int getVersion() {
        return 0;
    }

    @Override // org.libsdl.app.HIDDevice
    public boolean open() {
        UsbDeviceConnection usbDeviceConnectionOpenDevice = this.mManager.getUSBManager().openDevice(this.mDevice);
        this.mConnection = usbDeviceConnectionOpenDevice;
        if (usbDeviceConnectionOpenDevice == null) {
            Log.w(TAG, "Unable to open USB device " + getDeviceName());
            return false;
        }
        UsbInterface usbInterface = this.mDevice.getInterface(this.mInterfaceIndex);
        if (!this.mConnection.claimInterface(usbInterface, true)) {
            Log.w(TAG, "Failed to claim interfaces on USB device " + getDeviceName());
            close();
            return false;
        }
        this.mClaimed = true;
        for (int i = 0; i < usbInterface.getEndpointCount(); i++) {
            UsbEndpoint endpoint = usbInterface.getEndpoint(i);
            int direction = endpoint.getDirection();
            if (direction != 0) {
                if (direction == 128 && this.mInputEndpoint == null) {
                    this.mInputEndpoint = endpoint;
                }
            } else if (this.mOutputEndpoint == null) {
                this.mOutputEndpoint = endpoint;
            }
        }
        if (this.mInputEndpoint != null) {
            this.mRunning = true;
            InputThread inputThread = new InputThread();
            this.mInputThread = inputThread;
            inputThread.start();
            return true;
        }
        Log.w(TAG, "Missing required endpoint on USB device " + getDeviceName());
        this.mConnection.releaseInterface(usbInterface);
        close();
        return false;
    }

    @Override // org.libsdl.app.HIDDevice
    public boolean readReport(byte[] bArr, boolean z) {
        int i;
        int i2;
        int length = bArr.length;
        byte b = bArr[0];
        UsbDeviceConnection usbDeviceConnection = this.mConnection;
        if (usbDeviceConnection == null) {
            Log.w(TAG, "readReport() called with no device connection");
            return false;
        }
        if (!this.mClaimed) {
            return !z;
        }
        if (b == 0) {
            i = length - 1;
            i2 = 1;
        } else {
            i = length;
            i2 = 0;
        }
        int iControlTransfer = usbDeviceConnection.controlTransfer(161, 1, ((z ? 3 : 1) << 8) | b, this.mInterface, bArr, i2, i, Content.DEFAULT_LIST_CAPACITY);
        if (iControlTransfer < 0) {
            StringBuilder sbW = new StringBuilder("getFeatureReport() returned ").append(iControlTransfer).append(" on device ");
            sbW.append(getDeviceName());
            Log.w(TAG, sbW.toString());
            return false;
        }
        if (i2 != 0) {
            iControlTransfer++;
            i++;
        }
        if (iControlTransfer != i) {
            bArr = Arrays.copyOfRange(bArr, 0, iControlTransfer);
        }
        this.mManager.HIDDeviceReportResponse(this.mDeviceId, bArr);
        return true;
    }

    @Override // org.libsdl.app.HIDDevice
    public void setFrozen(boolean z) {
        this.mFrozen = z;
        if (this.mConnection == null || this.mClaimed != z) {
            return;
        }
        UsbInterface usbInterface = this.mDevice.getInterface(this.mInterfaceIndex);
        UsbDeviceConnection usbDeviceConnection = this.mConnection;
        if (z) {
            boolean zReleaseInterface = usbDeviceConnection.releaseInterface(usbInterface);
            this.mClaimed = !zReleaseInterface;
            if (zReleaseInterface) {
                return;
            }
            Log.e(TAG, "Tried to release claim on USB device, but failed!");
            return;
        }
        boolean zClaimInterface = usbDeviceConnection.claimInterface(usbInterface, true);
        this.mClaimed = zClaimInterface;
        if (zClaimInterface) {
            return;
        }
        Log.e(TAG, "Tried to regain claim on USB device, but failed!");
    }

    @Override // org.libsdl.app.HIDDevice
    public void shutdown() {
        close();
        this.mManager = null;
    }

    @Override // org.libsdl.app.HIDDevice
    public int writeReport(byte[] bArr, boolean z) {
        int i;
        int i2;
        UsbDeviceConnection usbDeviceConnection = this.mConnection;
        if (usbDeviceConnection == null) {
            Log.w(TAG, "writeReport() called with no device connection");
            return -1;
        }
        if (!this.mClaimed) {
            Log.w(TAG, "writeReport() called but some other process currently owns the USB device");
            return -1;
        }
        if (!z) {
            UsbEndpoint usbEndpoint = this.mOutputEndpoint;
            if (usbEndpoint == null) {
                Log.e(TAG, "Tried to write an output report to an interface with no output endpoint!");
                return -1;
            }
            int iBulkTransfer = usbDeviceConnection.bulkTransfer(usbEndpoint, bArr, bArr.length, Content.DEFAULT_LIST_CAPACITY);
            if (iBulkTransfer != bArr.length) {
                StringBuilder sbW = new StringBuilder("writeOutputReport() returned ").append(iBulkTransfer).append(" on device ");
                sbW.append(getDeviceName());
                Log.w(TAG, sbW.toString());
            }
            return iBulkTransfer;
        }
        int length = bArr.length;
        byte b = bArr[0];
        if (b == 0) {
            i = length - 1;
            i2 = 1;
        } else {
            i = length;
            i2 = 0;
        }
        int iControlTransfer = usbDeviceConnection.controlTransfer(33, 9, b | 768, this.mInterface, bArr, i2, i, Content.DEFAULT_LIST_CAPACITY);
        if (iControlTransfer >= 0) {
            return i2 != 0 ? i + 1 : i;
        }
        StringBuilder sbW2 = new StringBuilder("writeFeatureReport() returned ").append(iControlTransfer).append(" on device ");
        sbW2.append(getDeviceName());
        Log.w(TAG, sbW2.toString());
        return -1;
    }
}
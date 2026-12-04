package com.limelight.binding.input.driver;

import com.limelight.nvstream.jni.MoonBridge;

public abstract class AbstractController {

    private final int deviceId;
    private final int vendorId;
    private final int productId;

    private UsbDriverListener listener;

    protected int buttonFlags, supportedButtonFlags;
    protected float leftTrigger, rightTrigger;
    protected float rightStickX, rightStickY;
    protected float leftStickX, leftStickY;
    protected float gyroX, gyroY, gyroZ;
    protected float accelX, accelY, accelZ;
    protected short capabilities;
    protected byte type;

    public int getControllerId() {
        return deviceId;
    }

    public int getVendorId() {
        return vendorId;
    }

    public int getProductId() {
        return productId;
    }

    public int getSupportedButtonFlags() {
        return supportedButtonFlags;
    }

    public short getCapabilities() {
        return capabilities;
    }

    public byte getType() {
        return type;
    }

    protected void setButtonFlag(int buttonFlag, int data) {
        if (data != 0) {
            buttonFlags |= buttonFlag;
        } else {
            buttonFlags &= ~buttonFlag;
        }
    }

    protected void reportInput() {
        listener.reportControllerState(deviceId, buttonFlags, leftStickX, leftStickY,
                rightStickX, rightStickY, leftTrigger, rightTrigger);
    }

    // New method to report motion events
    protected void reportMotion() {
        listener.reportControllerMotion(deviceId, MoonBridge.LI_MOTION_TYPE_GYRO, gyroX, gyroY, gyroZ);
        listener.reportControllerMotion(deviceId, MoonBridge.LI_MOTION_TYPE_ACCEL, accelX, accelY, accelZ);
    }

    public abstract boolean start();

    public abstract void stop();

    public AbstractController(int deviceId, UsbDriverListener listener, int vendorId, int productId) {
        this.deviceId = deviceId;
        this.listener = listener;
        this.vendorId = vendorId;
        this.productId = productId;
    }

    public abstract void rumble(short lowFreqMotor, short highFreqMotor);

    public abstract void rumbleTriggers(short leftTrigger, short rightTrigger);

    /**
     * Applies a DualSense adaptive-trigger effect on a controller with a direct
     * output path.
     *
     * The default implementation is a no-op because Android's InputDevice API
     * does not expose HID output reports. A USB driver that owns the HID
     * interface can override this method.
     *
     * @param eventFlags Valid trigger blocks: 0x04 right, 0x08 left.
     * @param typeLeft Raw left trigger effect mode.
     * @param typeRight Raw right trigger effect mode.
     * @param left Ten raw left effect parameters.
     * @param right Ten raw right effect parameters.
     * @return true if the effect was actually written to the controller.
     */
    public boolean setAdaptiveTriggers(byte eventFlags, byte typeLeft, byte typeRight,
                                       byte[] left, byte[] right) {
        // Not supported by Android's public gamepad path.
        return false;
    }

    protected void notifyDeviceRemoved() {
        listener.deviceRemoved(this);
    }

    protected void notifyDeviceAdded() {
        listener.deviceAdded(this);
    }
}

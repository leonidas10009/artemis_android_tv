package com.limelight.binding.input.dualsense;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.SystemClock;

import com.limelight.LimeLog;

import org.lsposed.hiddenapibypass.HiddenApiBypass;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.CRC32;

/**
 * Sends DualSense adaptive-trigger effects over Bluetooth.
 *
 * Android has no public HID-output API for a paired gamepad, so this uses the
 * hidden Bluetooth HID host {@code sendData} (or {@code setReport}) through
 * LSPosed's HiddenApiBypass. It only writes the two 11-byte trigger blocks; it
 * never touches Android's input path, rumble or LED handling. If the hidden
 * call, the HID service or the controller is unavailable, the caller falls back
 * to the normal gamepad path and the user is told once.
 *
 * The 78-byte Bluetooth report is report 0x31: a four-bit sequence, the 0x10
 * tag, the 47-byte common block, 24 reserved bytes and a CRC-32 seeded with
 * 0xA2. Trigger modes are limited to the documented firmware modes; unknown or
 * debug modes become "off" so a bad host packet cannot leave a trigger stuck.
 */
public final class DualSenseBluetoothTriggerSender {
    public enum Result {
        SENT,
        PENDING,
        NO_PAD,
        UNSUPPORTED,
        ERROR,
    }

    private static final int HID_HOST_PROFILE = 4;
    private static final int REPORT_TYPE_OUTPUT = 2;
    private static final int BT_REPORT_ID = 0x31;
    private static final int BT_REPORT_SIZE = 78;
    private static final int BT_COMMON_OFFSET = 3;
    private static final int TRIGGER_SIZE = 11;
    private static final int RIGHT_TRIGGER_OFFSET = BT_COMMON_OFFSET + 10;
    private static final int LEFT_TRIGGER_OFFSET = BT_COMMON_OFFSET + 21;
    private static final Pattern BLUETOOTH_ADDRESS =
            Pattern.compile("([0-9A-Fa-f]{2}(?::[0-9A-Fa-f]{2}){5})");

    private final Context context;
    private final BluetoothAdapter adapter;

    private volatile BluetoothProfile proxy;
    private volatile boolean opening;
    private volatile boolean closed;
    private volatile boolean proxyUnavailable;
    private long proxyStartedAt;

    private Method sendDataString;
    private Method sendDataBytes;
    private Method setReportString;
    private Method setReportBytes;
    private volatile Method working;

    private int sequence;
    private String lastError;

    private int lastFlags = -1;
    private int lastTypeLeft = -1;
    private int lastTypeRight = -1;
    private byte[] lastLeft;
    private byte[] lastRight;

    public DualSenseBluetoothTriggerSender(Context context) {
        this.context = context.getApplicationContext();
        BluetoothManager manager =
                (BluetoothManager) this.context.getSystemService(Context.BLUETOOTH_SERVICE);
        this.adapter = manager != null ? manager.getAdapter() : null;
    }

    /** True when Android 12+ needs BLUETOOTH_CONNECT before the hidden HID service can be used. */
    public boolean needsPermission() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
                != PackageManager.PERMISSION_GRANTED;
    }

    public boolean hasPermission() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
                == PackageManager.PERMISSION_GRANTED;
    }

    public String lastError() {
        return lastError;
    }

    /**
     * Sends one trigger update. Safe to call from the JNI callback thread.
     *
     * @param description InputDevice.toString(), which may expose the
     *                    Bluetooth address on some Android builds.
     * @param descriptor  InputDevice.getDescriptor(), which may expose it too.
     * @param allowSingleHid when true, a single connected HID device is used
     *                       even if its name does not say "DualSense"; the
     *                       caller has already checked the Sony PS5 IDs.
     */
    @SuppressLint("MissingPermission") // needsPermission()/hasPermission() gate the calls
    public Result send(int eventFlags, int typeLeft, int typeRight,
                       byte[] left, byte[] right,
                       String description, String descriptor, boolean allowSingleHid) {
        if (closed) {
            return Result.UNSUPPORTED;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || adapter == null) {
            return Result.UNSUPPORTED;
        }
        if (needsPermission()) {
            return Result.PENDING;
        }
        if (!adapter.isEnabled()) {
            return Result.NO_PAD;
        }

        BluetoothProfile host = proxy;
        if (host == null) {
            if (proxyUnavailable) {
                lastError = "Android's Bluetooth HID service is unavailable";
                return Result.UNSUPPORTED;
            }
            if (!opening) {
                startProfileProxy();
                return Result.PENDING;
            }
            if (SystemClock.elapsedRealtime() - proxyStartedAt > 5000) {
                lastError = "Android's Bluetooth HID service did not answer";
                return Result.UNSUPPORTED;
            }
            return Result.PENDING;
        }

        resolveMethods(host);
        if (working == null) {
            lastError = "Android's hidden Bluetooth HID report method was not found";
            return Result.UNSUPPORTED;
        }

        String address = addressFrom(description, descriptor);
        List<BluetoothDevice> pads = connectedDualSenses(host, address, allowSingleHid);
        if (pads.isEmpty()) {
            lastError = "No connected Bluetooth DualSense was found";
            clearCachedEffect();
            return Result.NO_PAD;
        }
        if (pads.size() > 1) {
            lastError = "More than one Bluetooth DualSense is connected";
            clearCachedEffect();
            return Result.UNSUPPORTED;
        }

        if (isSameEffect(eventFlags, typeLeft, typeRight, left, right)) {
            return Result.SENT;
        }

        byte[] report = buildReport(eventFlags, typeLeft, typeRight, left, right);
        try {
            if (invoke(host, working, pads.get(0), report)) {
                cacheEffect(eventFlags, typeLeft, typeRight, left, right);
                return Result.SENT;
            }
            working = null;
            clearCachedEffect();
            lastError = "Android's Bluetooth HID report call returned false";
            return Result.ERROR;
        } catch (Throwable t) {
            working = null;
            clearCachedEffect();
            lastError = t.toString();
            return Result.ERROR;
        }
    }

    /** Releases the Bluetooth HID profile proxy. Safe to call twice. */
    public void close() {
        closed = true;
        clearCachedEffect();
        BluetoothProfile host = proxy;
        proxy = null;
        if (host != null && adapter != null) {
            try {
                adapter.closeProfileProxy(HID_HOST_PROFILE, host);
            } catch (RuntimeException ignored) {
            }
        }
    }

    private void startProfileProxy() {
        if (opening || adapter == null) {
            return;
        }
        opening = true;
        proxyStartedAt = SystemClock.elapsedRealtime();
        try {
            boolean requested = adapter.getProfileProxy(context, new BluetoothProfile.ServiceListener() {
                @Override
                public void onServiceConnected(int profile, BluetoothProfile connected) {
                    opening = false;
                    proxyUnavailable = false;
                    if (profile != HID_HOST_PROFILE) {
                        return;
                    }
                    if (closed) {
                        adapter.closeProfileProxy(HID_HOST_PROFILE, connected);
                        return;
                    }
                    proxy = connected;
                    resolveMethods(connected);
                }

                @Override
                public void onServiceDisconnected(int profile) {
                    if (profile == HID_HOST_PROFILE) {
                        proxy = null;
                        working = null;
                        opening = false;
                        clearCachedEffect();
                        LimeLog.warning("DualSense: Bluetooth HID service disconnected");
                    }
                }
            }, HID_HOST_PROFILE);
            if (!requested) {
                opening = false;
                proxyUnavailable = true;
                lastError = "Android refused the Bluetooth HID profile proxy";
            }
        } catch (Throwable t) {
            opening = false;
            proxyUnavailable = true;
            lastError = "getProfileProxy failed: " + t;
            LimeLog.warning("DualSense: " + lastError);
        }
    }

    @SuppressLint("MissingPermission") // send() checks BLUETOOTH_CONNECT before this method
    private List<BluetoothDevice> connectedDualSenses(BluetoothProfile host, String address,
                                                      boolean allowSingleHid) {
        List<BluetoothDevice> all = new ArrayList<>();
        List<BluetoothDevice> gamepads = new ArrayList<>();
        BluetoothDevice addressed = null;
        List<BluetoothDevice> named = new ArrayList<>();
        try {
            for (BluetoothDevice device : host.getConnectedDevices()) {
                all.add(device);
                if (address != null && address.equalsIgnoreCase(device.getAddress())) {
                    addressed = device;
                }
                String name = device.getName();
                if (name != null && name.toLowerCase(Locale.ROOT).contains("dualsense")) {
                    named.add(device);
                }
                try {
                    if (device.getBluetoothClass() != null
                            && device.getBluetoothClass().getDeviceClass() == 0x0540) {
                        // BluetoothClass.Device.PERIPHERAL_GAMEPAD
                        gamepads.add(device);
                    }
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable t) {
            lastError = "Could not list Bluetooth HID devices: " + t;
            LimeLog.warning("DualSense: " + lastError);
            return named;
        }

        List<BluetoothDevice> result = new ArrayList<>();
        if (addressed != null) {
            result.add(addressed);
        } else if (!named.isEmpty()) {
            result.addAll(named);
        } else if (allowSingleHid && gamepads.size() == 1) {
            // The HID name is often just "Wireless Controller"; the caller
            // already verified the Sony PS5 vendor/product IDs.
            result.add(gamepads.get(0));
        } else if (allowSingleHid && all.size() == 1) {
            result.add(all.get(0));
        }
        return result;
    }

    private static String addressFrom(String description, String descriptor) {
        String address = firstAddress(description);
        return address != null ? address : firstAddress(descriptor);
    }

    private static String firstAddress(String text) {
        if (text == null) {
            return null;
        }
        Matcher matcher = BLUETOOTH_ADDRESS.matcher(text);
        return matcher.find() ? matcher.group(1).toUpperCase(Locale.ROOT) : null;
    }

    private synchronized void resolveMethods(BluetoothProfile host) {
        if (working != null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                HiddenApiBypass.addHiddenApiExemptions("Landroid/bluetooth/BluetoothHidHost;");
            } catch (Throwable ignored) {
                // The lookup below still reports UNSUPPORTED on failure.
            }
        }
        List<Class<?>> classes = new ArrayList<>();
        classes.add(host.getClass());
        try {
            Class<?> hidHost = Class.forName("android.bluetooth.BluetoothHidHost");
            if (hidHost != host.getClass()) {
                classes.add(hidHost);
            }
        } catch (Throwable ignored) {
        }

        Method foundSendString = null;
        Method foundSendBytes = null;
        Method foundSetString = null;
        Method foundSetBytes = null;
        for (Class<?> start : classes) {
            for (Class<?> type = start; type != null; type = type.getSuperclass()) {
                List<?> methods;
                try {
                    // HiddenApiBypass is only necessary (and only safe to use) on Android 9+.
                    // send() already refuses to reach this method below API 28, but the explicit
                    // guard also keeps lint and static analysis honest.
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        methods = HiddenApiBypass.getDeclaredMethods(type);
                    } else {
                        methods = java.util.Arrays.asList(type.getDeclaredMethods());
                    }
                } catch (Throwable t) {
                    continue;
                }
                for (Object item : methods) {
                    if (!(item instanceof Method)) {
                        continue;
                    }
                    Method method = (Method) item;
                    Class<?>[] parameters = method.getParameterTypes();
                    if (parameters.length < 2
                            || !BluetoothDevice.class.isAssignableFrom(parameters[0])) {
                        continue;
                    }
                    Class<?> payload = parameters[parameters.length - 1];
                    boolean bytes = payload == byte[].class;
                    if (!bytes && payload != String.class) {
                        continue;
                    }
                    try {
                        method.setAccessible(true);
                    } catch (RuntimeException ignored) {
                    }
                    if (method.getName().equals("sendData") && parameters.length == 2) {
                        if (bytes && foundSendBytes == null) {
                            foundSendBytes = method;
                        } else if (!bytes && foundSendString == null) {
                            foundSendString = method;
                        }
                    } else if (method.getName().equals("setReport") && parameters.length == 3
                            && isReportType(parameters[1])) {
                        if (bytes && foundSetBytes == null) {
                            foundSetBytes = method;
                        } else if (!bytes && foundSetString == null) {
                            foundSetString = method;
                        }
                    }
                }
            }
        }

        sendDataString = foundSendString;
        sendDataBytes = foundSendBytes;
        setReportString = foundSetString;
        setReportBytes = foundSetBytes;
        // sendData writes on the interrupt channel and is the form that works on
        // tested devices; setReport is only a fallback.
        if (sendDataString != null) {
            working = sendDataString;
        } else if (sendDataBytes != null) {
            working = sendDataBytes;
        } else if (setReportString != null) {
            working = setReportString;
        } else {
            working = setReportBytes;
        }
        if (working != null) {
            LimeLog.info("DualSense: Bluetooth trigger path uses " + working.getName()
                    + "(" + (working.getParameterTypes()[working.getParameterTypes().length - 1].getSimpleName()) + ")");
        }
    }

    private boolean invoke(BluetoothProfile host, Method method,
                           BluetoothDevice device, byte[] report) throws Exception {
        Class<?>[] parameters = method.getParameterTypes();
        boolean bytes = parameters[parameters.length - 1] == byte[].class;
        Object payload = bytes ? report.clone() : hex(report);
        Object result;
        if (method.getName().equals("setReport")) {
            Object reportType = parameters[1] == byte.class || parameters[1] == Byte.class
                    ? Byte.valueOf((byte) REPORT_TYPE_OUTPUT)
                    : Integer.valueOf(REPORT_TYPE_OUTPUT);
            result = method.invoke(host, device, reportType, payload);
        } else {
            result = method.invoke(host, device, payload);
        }
        return Boolean.TRUE.equals(result);
    }

    private static boolean isReportType(Class<?> type) {
        return type == byte.class || type == Byte.class
                || type == int.class || type == Integer.class;
    }

    private static String hex(byte[] report) {
        final char[] digits = "0123456789ABCDEF".toCharArray();
        char[] out = new char[report.length * 2];
        for (int i = 0; i < report.length; i++) {
            out[2 * i] = digits[(report[i] >> 4) & 0x0F];
            out[2 * i + 1] = digits[report[i] & 0x0F];
        }
        return new String(out);
    }

    private boolean isSameEffect(int eventFlags, int typeLeft, int typeRight,
                                 byte[] left, byte[] right) {
        return lastFlags == eventFlags
                && lastTypeLeft == typeLeft
                && lastTypeRight == typeRight
                && java.util.Arrays.equals(lastLeft, left)
                && java.util.Arrays.equals(lastRight, right);
    }

    private void cacheEffect(int eventFlags, int typeLeft, int typeRight,
                             byte[] left, byte[] right) {
        lastFlags = eventFlags;
        lastTypeLeft = typeLeft;
        lastTypeRight = typeRight;
        lastLeft = left != null ? left.clone() : null;
        lastRight = right != null ? right.clone() : null;
    }

    private void clearCachedEffect() {
        lastFlags = -1;
        lastTypeLeft = -1;
        lastTypeRight = -1;
        lastLeft = null;
        lastRight = null;
    }

    private byte[] buildReport(int eventFlags, int typeLeft, int typeRight,
                               byte[] left, byte[] right) {
        byte[] report = buildBluetoothReport(sequence, eventFlags, typeLeft, typeRight, left, right);
        sequence = (sequence + 1) & 0x0F;
        return report;
    }

    /** Package-visible for the JVM report-layout test. */
    static byte[] buildBluetoothReport(int sequence, int eventFlags,
                                       int typeLeft, int typeRight,
                                       byte[] left, byte[] right) {
        byte[] report = new byte[BT_REPORT_SIZE];
        report[0] = (byte) BT_REPORT_ID;
        report[1] = (byte) ((sequence & 0x0F) << 4);
        report[2] = 0x10;

        int flags = 0;
        if ((eventFlags & 0x04) != 0) {
            flags |= 0x04;
            writeTrigger(report, RIGHT_TRIGGER_OFFSET, typeRight, right);
        }
        if ((eventFlags & 0x08) != 0) {
            flags |= 0x08;
            writeTrigger(report, LEFT_TRIGGER_OFFSET, typeLeft, left);
        }
        report[BT_COMMON_OFFSET] = (byte) flags;

        CRC32 crc = new CRC32();
        crc.update(0xA2);
        crc.update(report, 0, BT_REPORT_SIZE - 4);
        int value = (int) crc.getValue();
        report[BT_REPORT_SIZE - 4] = (byte) value;
        report[BT_REPORT_SIZE - 3] = (byte) (value >>> 8);
        report[BT_REPORT_SIZE - 2] = (byte) (value >>> 16);
        report[BT_REPORT_SIZE - 1] = (byte) (value >>> 24);
        return report;
    }

    private static void writeTrigger(byte[] report, int offset, int type, byte[] parameters) {
        int mode = type & 0xFF;
        if (!isKnownMode(mode)) {
            mode = 0x05;
        }
        report[offset] = (byte) mode;
        if (mode == 0x05) {
            return;
        }
        if (parameters != null) {
            System.arraycopy(parameters, 0, report, offset + 1,
                    Math.min(TRIGGER_SIZE - 1, parameters.length));
        }
    }

    /**
     * The documented and safe firmware modes. Debug/calibration modes are
     * deliberately rejected because they can leave a trigger stuck until reset.
     */
    private static boolean isKnownMode(int mode) {
        switch (mode) {
            case 0x01: // legacy continuous resistance
            case 0x02: // legacy section resistance
            case 0x05: // off
            case 0x06: // legacy vibration
            case 0x11: // limited continuous resistance
            case 0x12: // limited section resistance
            case 0x21: // feedback / continuous resistance
            case 0x22: // bow
            case 0x23: // galloping
            case 0x25: // weapon / section resistance
            case 0x26: // vibration
            case 0x27: // machine
                return true;
            default:
                return false;
        }
    }
}

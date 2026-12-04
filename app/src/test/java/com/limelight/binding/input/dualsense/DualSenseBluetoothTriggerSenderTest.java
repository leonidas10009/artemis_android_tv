package com.limelight.binding.input.dualsense;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.zip.CRC32;

public class DualSenseBluetoothTriggerSenderTest {
    private static byte[] params(int first) {
        byte[] values = new byte[10];
        for (int i = 0; i < values.length; i++) {
            values[i] = (byte) (first + i);
        }
        return values;
    }

    @Test
    public void buildsBluetoothReportWithBothTriggerBlocksAndCrc() {
        byte[] right = params(0x24);
        byte[] left = params(0x10);
        byte[] report = DualSenseBluetoothTriggerSender.buildBluetoothReport(
                0, 0x0C, 0x21, 0x25, left, right);

        assertEquals(78, report.length);
        assertEquals(0x31, report[0] & 0xFF);
        assertEquals(0x00, report[1] & 0xFF);
        assertEquals(0x10, report[2] & 0xFF);
        assertEquals(0x0C, report[3] & 0xFF);
        assertEquals(0x25, report[13] & 0xFF);
        assertEquals(0x24, report[14] & 0xFF);
        assertEquals(0x21, report[24] & 0xFF);
        assertEquals(0x10, report[25] & 0xFF);

        CRC32 crc = new CRC32();
        crc.update(0xA2);
        crc.update(report, 0, 74);
        int expected = (int) crc.getValue();
        assertEquals(expected & 0xFF, report[74] & 0xFF);
        assertEquals((expected >>> 8) & 0xFF, report[75] & 0xFF);
        assertEquals((expected >>> 16) & 0xFF, report[76] & 0xFF);
        assertEquals((expected >>> 24) & 0xFF, report[77] & 0xFF);
    }

    @Test
    public void onlySetsTheRequestedTriggerBlock() {
        byte[] report = DualSenseBluetoothTriggerSender.buildBluetoothReport(
                2, 0x04, 0x21, 0x25, params(1), params(2));

        assertEquals(0x20, report[1] & 0xFF);
        assertEquals(0x04, report[3] & 0xFF);
        assertEquals(0x25, report[13] & 0xFF);
        assertEquals(0x00, report[24] & 0xFF);
    }

    @Test
    public void rejectsUnknownAndDebugTriggerModes() {
        byte[] report = DualSenseBluetoothTriggerSender.buildBluetoothReport(
                0, 0x0C, 0xFC, 0xFF, params(1), params(2));

        assertEquals(0x05, report[13] & 0xFF);
        assertEquals(0x05, report[24] & 0xFF);
        for (int i = 14; i <= 23; i++) {
            assertEquals(0, report[i]);
        }
        for (int i = 25; i <= 34; i++) {
            assertEquals(0, report[i]);
        }
    }

    @Test
    public void acceptsOffModeWithNoParameters() {
        byte[] report = DualSenseBluetoothTriggerSender.buildBluetoothReport(
                0, 0x0C, 0x05, 0x05, params(1), params(2));

        assertEquals(0x05, report[13] & 0xFF);
        assertEquals(0x05, report[24] & 0xFF);
    }

    @Test
    public void sequenceIsMaskedToFourBits() {
        byte[] report = DualSenseBluetoothTriggerSender.buildBluetoothReport(
                0x1F, 0x0C, 0x05, 0x05, params(1), params(2));

        assertEquals(0xF0, report[1] & 0xFF);
    }

    @Test
    public void noEventFlagsLeavesBothTriggerBlocksDisabled() {
        byte[] report = DualSenseBluetoothTriggerSender.buildBluetoothReport(
                0, 0x00, 0x21, 0x25, params(1), params(2));

        assertEquals(0x00, report[3] & 0xFF);
        assertEquals(0x00, report[13] & 0xFF);
        assertEquals(0x00, report[24] & 0xFF);
    }
}

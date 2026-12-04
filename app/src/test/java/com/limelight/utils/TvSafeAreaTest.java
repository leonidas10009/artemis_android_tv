package com.limelight.utils;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertArrayEquals;

/**
 * Ensures the TV overscan margin is derived from the physical panel size.
 *
 * <p>A fixed 24 dp margin is 2.5% of a 1080p panel but only 1.25% of a 4K
 * panel when the manufacturer keeps 320 dpi. The UI must use 5% per edge so
 * content near the corners is not hidden by TV overscan at either resolution.</p>
 */
@Config(sdk = {33})
@RunWith(RobolectricTestRunner.class)
public class TvSafeAreaTest {

    @Test
    public void fullHdPanel_usesFivePercentMargins() {
        assertArrayEquals(new int[] { 96, 54 },
                UiHelper.computeTvSafeAreaPixels(1920, 1080, 2.0f));
    }

    @Test
    public void ultraHdPanel_doublesThePhysicalMargin() {
        assertArrayEquals(new int[] { 192, 108 },
                UiHelper.computeTvSafeAreaPixels(3840, 2160, 2.0f));
    }

    @Test
    public void hdReadyPanel_respectsFivePercent() {
        assertArrayEquals(new int[] { 64, 36 },
                UiHelper.computeTvSafeAreaPixels(1280, 720, 1.25f));
    }

    @Test
    public void smallPanel_keepsTwentyFourDpMinimum() {
        assertArrayEquals(new int[] { 43, 24 },
                UiHelper.computeTvSafeAreaPixels(854, 480, 1.0f));
    }

    @Test
    public void streamMargin_twoPercentAtFullHd() {
        assertArrayEquals(new int[] { 38, 22 },
                UiHelper.computeOverscanMargins(1920, 1080, 2));
    }

    @Test
    public void streamMargin_fivePercentAtUltraHd() {
        assertArrayEquals(new int[] { 192, 108 },
                UiHelper.computeOverscanMargins(3840, 2160, 5));
    }

    @Test
    public void streamMargin_zeroDisablesCompensation() {
        assertArrayEquals(new int[] { 0, 0 },
                UiHelper.computeOverscanMargins(1920, 1080, 0));
    }
}

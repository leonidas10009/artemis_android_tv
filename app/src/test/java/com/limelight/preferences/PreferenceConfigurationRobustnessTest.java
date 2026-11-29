package com.limelight.preferences;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;
import androidx.test.core.app.ApplicationProvider;

import com.limelight.profiles.ProfilesManager;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Regression tests for preference parsing and for settings that used to be
 * wired to the wrong key (or not wired at all).
 */
@Config(sdk = 33, shadows = {com.limelight.shadows.ShadowMoonBridge.class})
@RunWith(RobolectricTestRunner.class)
public class PreferenceConfigurationRobustnessTest {

    private Context context;
    private SharedPreferences prefs;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        try {
            java.lang.reflect.Field instanceField = ProfilesManager.class.getDeclaredField("instance");
            instanceField.setAccessible(true);
            instanceField.set(null, null);
        } catch (Exception e) {
            throw new AssertionError("Unable to reset ProfilesManager", e);
        }
        prefs = PreferenceManager.getDefaultSharedPreferences(context);
        prefs.edit().clear().commit();
    }

    @Test
    public void corruptedValuesFallBackToDefaults() {
        prefs.edit()
                .putString("list_resolution", "not-a-resolution")
                .putString("list_fps", "not-a-number")
                .putString("render_mode_list", "stereo")
                .putString("mouse_mode_list", "trackpad")
                .commit();

        PreferenceConfiguration config = PreferenceConfiguration.readPreferences(context);

        assertEquals(1280, config.width);
        assertEquals(720, config.height);
        assertEquals(60f, config.fps, 0.001f);
        assertEquals(0, config.renderMode);
    }

    @Test
    public void forceTightThresholdsKeyIsRead() {
        prefs.edit().putBoolean("checkbox_forceTightThresholds", true).commit();

        PreferenceConfiguration config = PreferenceConfiguration.readPreferences(context);

        assertTrue(config.forceTightThresholds);
    }

    @Test
    public void joyConFixSupportsNewAndLegacyKeys() {
        prefs.edit().putBoolean("checkbox_enable_joyconfix", true).commit();
        assertTrue(PreferenceConfiguration.readPreferences(context).enableJoyConFix);

        prefs.edit()
                .remove("checkbox_enable_joyconfix")
                .putBoolean("checkbox_joycon_fix", true)
                .commit();
        assertTrue(PreferenceConfiguration.readPreferences(context).enableJoyConFix);
    }
}

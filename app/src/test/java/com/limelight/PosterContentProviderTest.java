package com.limelight;

import android.net.Uri;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.FileNotFoundException;

import static org.junit.Assert.fail;

@Config(sdk = 33)
@RunWith(RobolectricTestRunner.class)
public class PosterContentProviderTest {

    @Test
    public void invalidAppIdIsRejectedWithoutCrashing() throws Exception {
        PosterContentProvider provider = Robolectric.buildContentProvider(PosterContentProvider.class).create().get();
        Uri uri = PosterContentProvider.createBoxArtUri(
                "00000000-0000-0000-0000-000000000000", "not-an-app-id");
        try {
            provider.openFile(uri, "r");
            fail("Malformed app id must be rejected");
        } catch (FileNotFoundException expected) {
            // Expected: exported provider must not propagate NumberFormatException.
        }
    }

    @Test
    public void invalidUuidIsRejected() throws Exception {
        PosterContentProvider provider = Robolectric.buildContentProvider(PosterContentProvider.class).create().get();
        Uri uri = PosterContentProvider.createBoxArtUri("../../escape", "1");
        try {
            provider.openFile(uri, "r");
            fail("Malformed UUID must be rejected");
        } catch (FileNotFoundException expected) {
            // Expected.
        }
    }
}

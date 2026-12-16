package com.limelight.grid.assets;

import android.content.Context;
import android.graphics.Bitmap;

import androidx.test.core.app.ApplicationProvider;

import com.limelight.nvstream.http.ComputerDetails;
import com.limelight.nvstream.http.NvApp;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.UUID;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class DiskAssetLoaderTest {
    private DiskAssetLoader loader;
    private CachedAppAssetLoader.LoaderTuple tuple;
    private File file;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        loader = new DiskAssetLoader(context);
        ComputerDetails computer = new ComputerDetails();
        computer.uuid = UUID.randomUUID().toString();
        tuple = new CachedAppAssetLoader.LoaderTuple(computer, new NvApp("Test", "", 42, false));
        file = loader.getFile(computer.uuid, 42);
    }

    @After
    public void tearDown() {
        loader.deleteAssetsForComputer(tuple.computer.uuid);
    }

    private byte[] artwork() {
        Bitmap bitmap = Bitmap.createBitmap(32, 48, Bitmap.Config.ARGB_8888);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output));
        return output.toByteArray();
    }

    @Test
    public void validArtworkCanBeReadFromCache() {
        loader.populateCacheWithStream(tuple, new ByteArrayInputStream(artwork()));
        assertTrue(loader.checkCacheExists(tuple));
        assertNotNull(loader.loadBitmapFromCache(tuple, 1));
    }

    @Test
    public void interruptedDownloadPreservesPreviousArtwork() throws IOException {
        byte[] previous = artwork();
        loader.populateCacheWithStream(tuple, new ByteArrayInputStream(previous));
        loader.populateCacheWithStream(tuple, new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("Connection closed");
            }
        });
        assertArrayEquals(previous, Files.readAllBytes(file.toPath()));
    }

    @Test
    public void invalidResponseIsNotCached() {
        loader.populateCacheWithStream(tuple, new ByteArrayInputStream(new byte[] {1, 2, 3}));
        assertFalse(file.exists());
    }
}

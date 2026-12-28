package android.content.res;

import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import opti.Native;

public final class AssetManager implements AutoCloseable {
    public static final int ACCESS_UNKNOWN = 0, ACCESS_RANDOM = 1, ACCESS_STREAMING = 2, ACCESS_BUFFER = 3;

    public final class AssetInputStream extends ByteArrayInputStream {
        AssetInputStream(byte[] b) {
            super(b);
        }
    }

    public InputStream open(String name) throws IOException {
        byte[] b = Native.zipRead("assets/" + name);
        if (b == null) throw new FileNotFoundException(name);
        return new AssetInputStream(b);
    }

    public InputStream open(String name, int mode) throws IOException {
        return open(name);
    }

    public String[] list(String dir) throws IOException {
        return Native.zipList(dir.isEmpty() ? "assets" : "assets/" + dir);
    }

    public String[] getLocales() {
        return new String[] {"en", "ru"};
    }

    public void close() {}
}

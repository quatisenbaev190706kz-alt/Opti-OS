package opti;

import java.io.FileDescriptor;
import java.io.IOException;

/** Files; implemented in crates/dexvm/src/files.rs. */
public final class Files {
    private Files() {}

    /** The app's own directory. */
    public static native String home();
    /** 1 file, 2 directory, 3 something else; bytes; ms since 1970; 1 read + 2 write + 4 execute. Null if there is none. */
    public static native long[] stat(String path);
    public static native String[] list(String path);
    /** An absolute path without links and dots, or null. */
    public static native String real(String path);

    public static final int NEW = 0, DIRECTORY = 1, DELETE = 2, RENAME = 3, READ_ONLY = 4, WRITABLE = 5;
    public static native boolean change(int what, String path, String to) throws IOException;
    public static native boolean touch(String path, long ms);
    /** Free and all bytes of the disk a path is on. */
    public static native long[] space(String path);

    public static final int READ = 0, WRITE = 1, APPEND = 2, BOTH = 3;
    public static native void open(FileDescriptor f, String path, int how) throws IOException;
    public static native void close(FileDescriptor f);
    public static native boolean isOpen(FileDescriptor f);
    /** -1 at the end; ranges are not checked. */
    public static native int read(FileDescriptor f, byte[] b, int off, int len) throws IOException;
    public static native void write(FileDescriptor f, byte[] b, int off, int len) throws IOException;
    /** Moves to a place, or with -1 only tells where it is. */
    public static native long seek(FileDescriptor f, long to) throws IOException;
    /** Its length, after setting it unless that is negative. */
    public static native long length(FileDescriptor f, long set) throws IOException;
    public static native void sync(FileDescriptor f) throws IOException;

    public static byte[] read(java.io.InputStream in) throws IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] b = new byte[8192];
        for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
        return out.toByteArray();
    }
}

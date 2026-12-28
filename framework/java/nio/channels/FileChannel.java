package java.nio.channels;

import java.io.FileDescriptor;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.MappedByteBuffer;
import opti.Files;

public class FileChannel implements ByteChannel {
    public static class MapMode {
        public static final MapMode READ_ONLY = new MapMode(), READ_WRITE = new MapMode(), PRIVATE = new MapMode();
    }

    private final FileDescriptor fd;

    /** For the file streams. */
    public FileChannel(FileDescriptor f) {
        fd = f;
    }

    public final boolean isOpen() {
        return Files.isOpen(fd);
    }

    public final void close() {
        Files.close(fd);
    }

    public int read(ByteBuffer b) throws IOException {
        byte[] v = new byte[Math.min(b.remaining(), 1 << 16)];
        int n = Files.read(fd, v, 0, v.length);
        if (n > 0) b.put(v, 0, n);
        return n;
    }

    public int read(ByteBuffer b, long at) throws IOException {
        long was = position();
        Files.seek(fd, at);
        int n = read(b);
        Files.seek(fd, was);
        return n;
    }

    public int write(ByteBuffer b) throws IOException {
        byte[] v = new byte[b.remaining()];
        b.get(v);
        Files.write(fd, v, 0, v.length);
        return v.length;
    }

    public int write(ByteBuffer b, long at) throws IOException {
        long was = position();
        Files.seek(fd, at);
        int n = write(b);
        Files.seek(fd, was);
        return n;
    }

    public long position() throws IOException {
        return Files.seek(fd, -1);
    }

    public FileChannel position(long p) throws IOException {
        Files.seek(fd, p);
        return this;
    }

    public long size() throws IOException {
        return Files.length(fd, -1);
    }

    public FileChannel truncate(long n) throws IOException {
        if (n < size()) Files.length(fd, n);
        return this;
    }

    public void force(boolean all) throws IOException {
        Files.sync(fd);
    }

    public long transferTo(long at, long n, WritableByteChannel to) throws IOException {
        long was = position(), done = 0;
        Files.seek(fd, at);
        while (done < n) {
            ByteBuffer b = ByteBuffer.allocate((int) Math.min(n - done, 1 << 16));
            if (read(b) <= 0) break;
            b.flip();
            done += to.write(b);
        }
        Files.seek(fd, was);
        return done;
    }

    public long transferFrom(ReadableByteChannel from, long at, long n) throws IOException {
        long was = position(), done = 0;
        Files.seek(fd, at);
        while (done < n) {
            ByteBuffer b = ByteBuffer.allocate((int) Math.min(n - done, 1 << 16));
            if (from.read(b) <= 0) break;
            b.flip();
            done += write(b);
        }
        Files.seek(fd, was);
        return done;
    }

    public MappedByteBuffer map(MapMode m, long at, long n) throws IOException {
        long was = position();
        byte[] v = new byte[(int) n];
        Files.seek(fd, at);
        for (int i = 0, k; i < v.length && (k = Files.read(fd, v, i, v.length - i)) > 0; i += k);
        Files.seek(fd, was);
        return new MappedByteBuffer(v, m == MapMode.READ_ONLY);
    }

    public FileLock lock() {
        return new FileLock();
    }

    public FileLock tryLock() {
        return new FileLock();
    }
}

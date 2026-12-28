package java.io;

import opti.Files;

public class FileOutputStream extends OutputStream {
    private final FileDescriptor fd;

    static void open(FileDescriptor fd, String path, int how) throws FileNotFoundException {
        try {
            Files.open(fd, path, how);
        } catch (IOException e) {
            throw new FileNotFoundException(path + ": open failed: " + e.getMessage());
        }
    }

    public FileOutputStream(String path) throws FileNotFoundException {
        this(path, false);
    }

    public FileOutputStream(String path, boolean append) throws FileNotFoundException {
        if (path == null) throw new NullPointerException();
        fd = new FileDescriptor();
        open(fd, path, append ? Files.APPEND : Files.WRITE);
    }

    public FileOutputStream(File f) throws FileNotFoundException {
        this(f.getPath(), false);
    }

    public FileOutputStream(File f, boolean append) throws FileNotFoundException {
        this(f.getPath(), append);
    }

    public FileOutputStream(FileDescriptor f) {
        fd = f;
    }

    public final FileDescriptor getFD() {
        return fd;
    }

    public java.nio.channels.FileChannel getChannel() {
        return new java.nio.channels.FileChannel(fd);
    }

    public void write(int v) throws IOException {
        write(new byte[] {(byte) v}, 0, 1);
    }

    public void write(byte[] b, int off, int len) throws IOException {
        if ((off | len) < 0 || len > b.length - off) throw new IndexOutOfBoundsException();
        Files.write(fd, b, off, len);
    }

    public void close() throws IOException {
        Files.close(fd);
    }
}

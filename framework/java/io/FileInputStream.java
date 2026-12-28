package java.io;

import opti.Files;

public class FileInputStream extends InputStream {
    private final FileDescriptor fd;

    public FileInputStream(String path) throws FileNotFoundException {
        if (path == null) throw new NullPointerException();
        fd = new FileDescriptor();
        FileOutputStream.open(fd, path, Files.READ);
    }

    public FileInputStream(File f) throws FileNotFoundException {
        this(f.getPath());
    }

    public FileInputStream(FileDescriptor f) {
        fd = f;
    }

    public final FileDescriptor getFD() {
        return fd;
    }

    public java.nio.channels.FileChannel getChannel() {
        return new java.nio.channels.FileChannel(fd);
    }

    public int read() throws IOException {
        byte[] b = new byte[1];
        return read(b, 0, 1) < 0 ? -1 : b[0] & 255;
    }

    public int read(byte[] b, int off, int len) throws IOException {
        if ((off | len) < 0 || len > b.length - off) throw new IndexOutOfBoundsException();
        return Files.read(fd, b, off, len);
    }

    public int available() throws IOException {
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, Files.length(fd, -1) - Files.seek(fd, -1)));
    }

    public long skip(long n) throws IOException {
        if (n <= 0) return 0;
        long at = Files.seek(fd, -1);
        return Files.seek(fd, at + n) - at;
    }

    public void close() throws IOException {
        Files.close(fd);
    }
}

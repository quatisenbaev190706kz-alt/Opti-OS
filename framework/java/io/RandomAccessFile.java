package java.io;

import opti.Files;

public class RandomAccessFile implements DataInput, DataOutput, Closeable {
    private final FileDescriptor fd = new FileDescriptor();
    private final DataInputStream in = new DataInputStream(new FileInputStream(fd));
    private final DataOutputStream out = new DataOutputStream(new FileOutputStream(fd));

    public RandomAccessFile(String path, String mode) throws FileNotFoundException {
        if (!mode.startsWith("r")) throw new IllegalArgumentException("Illegal mode \"" + mode + "\"");
        FileOutputStream.open(fd, path, mode.equals("r") ? Files.READ : Files.BOTH);
    }

    public RandomAccessFile(File f, String mode) throws FileNotFoundException {
        this(f.getPath(), mode);
    }

    public final FileDescriptor getFD() {
        return fd;
    }

    public final java.nio.channels.FileChannel getChannel() {
        return new java.nio.channels.FileChannel(fd);
    }

    public long getFilePointer() throws IOException {
        return Files.seek(fd, -1);
    }

    public void seek(long to) throws IOException {
        if (to < 0) throw new IOException("offset < 0: " + to);
        Files.seek(fd, to);
    }

    public long length() throws IOException {
        return Files.length(fd, -1);
    }

    public void setLength(long n) throws IOException {
        Files.length(fd, n);
        if (getFilePointer() > n) seek(n);
    }

    public void close() throws IOException {
        Files.close(fd);
    }

    public int read() throws IOException {
        return in.read();
    }

    public int read(byte[] b) throws IOException {
        return in.read(b, 0, b.length);
    }

    public int read(byte[] b, int off, int len) throws IOException {
        return in.read(b, off, len);
    }

    public final void readFully(byte[] b) throws IOException {
        in.readFully(b);
    }

    public final void readFully(byte[] b, int off, int len) throws IOException {
        in.readFully(b, off, len);
    }

    public int skipBytes(int n) throws IOException {
        return in.skipBytes((int) Math.min(n, length() - getFilePointer()));
    }

    public final boolean readBoolean() throws IOException {
        return in.readBoolean();
    }

    public final byte readByte() throws IOException {
        return in.readByte();
    }

    public final int readUnsignedByte() throws IOException {
        return in.readUnsignedByte();
    }

    public final short readShort() throws IOException {
        return in.readShort();
    }

    public final int readUnsignedShort() throws IOException {
        return in.readUnsignedShort();
    }

    public final char readChar() throws IOException {
        return in.readChar();
    }

    public final int readInt() throws IOException {
        return in.readInt();
    }

    public final long readLong() throws IOException {
        return in.readLong();
    }

    public final float readFloat() throws IOException {
        return in.readFloat();
    }

    public final double readDouble() throws IOException {
        return in.readDouble();
    }

    public final String readUTF() throws IOException {
        return in.readUTF();
    }

    public final String readLine() throws IOException {
        StringBuilder b = new StringBuilder();
        int c = read();
        if (c < 0) return null;
        for (; c >= 0 && c != '\n'; c = read()) {
            if (c != '\r') {
                b.append((char) c);
                continue;
            }
            long at = getFilePointer();
            if (read() != '\n') seek(at);
            break;
        }
        return b.toString();
    }

    public void write(int v) throws IOException {
        out.write(v);
    }

    public void write(byte[] b) throws IOException {
        out.write(b, 0, b.length);
    }

    public void write(byte[] b, int off, int len) throws IOException {
        out.write(b, off, len);
    }

    public final void writeBoolean(boolean v) throws IOException {
        out.writeBoolean(v);
    }

    public final void writeByte(int v) throws IOException {
        out.writeByte(v);
    }

    public final void writeShort(int v) throws IOException {
        out.writeShort(v);
    }

    public final void writeChar(int v) throws IOException {
        out.writeChar(v);
    }

    public final void writeInt(int v) throws IOException {
        out.writeInt(v);
    }

    public final void writeLong(long v) throws IOException {
        out.writeLong(v);
    }

    public final void writeFloat(float v) throws IOException {
        out.writeFloat(v);
    }

    public final void writeDouble(double v) throws IOException {
        out.writeDouble(v);
    }

    public final void writeBytes(String s) throws IOException {
        out.writeBytes(s);
    }

    public final void writeChars(String s) throws IOException {
        out.writeChars(s);
    }

    public final void writeUTF(String s) throws IOException {
        out.writeUTF(s);
    }
}

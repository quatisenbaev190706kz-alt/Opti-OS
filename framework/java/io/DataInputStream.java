package java.io;

public class DataInputStream extends FilterInputStream implements DataInput {
    public DataInputStream(InputStream in) {
        super(in);
    }

    public final void readFully(byte[] b) throws IOException {
        readFully(b, 0, b.length);
    }

    public final void readFully(byte[] b, int off, int len) throws IOException {
        for (int n = 0; n < len; ) {
            int r = in.read(b, off + n, len - n);
            if (r < 0) throw new EOFException();
            n += r;
        }
    }

    public final int skipBytes(int n) throws IOException {
        return (int) in.skip(n);
    }

    public final int readUnsignedByte() throws IOException {
        int c = in.read();
        if (c < 0) throw new EOFException();
        return c;
    }

    public final boolean readBoolean() throws IOException {
        return readUnsignedByte() != 0;
    }

    public final byte readByte() throws IOException {
        return (byte) readUnsignedByte();
    }

    public final int readUnsignedShort() throws IOException {
        int a = readUnsignedByte();
        return a << 8 | readUnsignedByte();
    }

    public final short readShort() throws IOException {
        return (short) readUnsignedShort();
    }

    public final char readChar() throws IOException {
        return (char) readUnsignedShort();
    }

    public final int readInt() throws IOException {
        int a = readUnsignedShort();
        return a << 16 | readUnsignedShort();
    }

    public final long readLong() throws IOException {
        long a = readInt();
        return a << 32 | readInt() & 0xffffffffL;
    }

    public final float readFloat() throws IOException {
        return Float.intBitsToFloat(readInt());
    }

    public final double readDouble() throws IOException {
        return Double.longBitsToDouble(readLong());
    }

    /** Java's own variant of UTF-8: two bytes for zero, three for each half of a pair. */
    public final String readUTF() throws IOException {
        byte[] b = new byte[readUnsignedShort()];
        readFully(b);
        StringBuilder s = new StringBuilder(b.length);
        for (int i = 0; i < b.length; ) {
            int c = b[i] & 255, more = c < 0x80 ? 0 : (c & 0xe0) == 0xc0 ? 1 : (c & 0xf0) == 0xe0 ? 2 : -1;
            if (more < 0 || i + more >= b.length) throw new IOException("malformed input around byte " + i);
            int v = more == 0 ? c : c & 0x3f >> more;
            for (int k = 1; k <= more; k++) v = v << 6 | b[i + k] & 0x3f;
            s.append((char) v);
            i += more + 1;
        }
        return s.toString();
    }

    @Deprecated
    public final String readLine() throws IOException {
        StringBuilder b = new StringBuilder();
        int c = in.read();
        if (c < 0) return null;
        for (; c >= 0 && c != '\n'; c = in.read()) if (c != '\r') b.append((char) c);
        return b.toString();
    }
}

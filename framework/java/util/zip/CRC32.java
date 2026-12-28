package java.util.zip;

public class CRC32 implements Checksum {
    private int crc;

    public void update(int b) {
        update(new byte[] {(byte) b}, 0, 1);
    }

    public void update(byte[] b) {
        update(b, 0, b.length);
    }

    public void update(byte[] b, int off, int len) {
        crc = opti.Native.crc32(crc, b, off, len);
    }

    public long getValue() {
        return crc & 0xffffffffL;
    }

    public void reset() {
        crc = 0;
    }
}

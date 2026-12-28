package java.util.zip;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;

public class GZIPInputStream extends InflaterInputStream {
    protected CRC32 crc = new CRC32();
    protected boolean eos;
    /** what the inflater has not used: the trailer, maybe another member */
    private int spare;

    public GZIPInputStream(InputStream in) throws IOException {
        this(in, 4096);
    }

    public GZIPInputStream(InputStream in, int size) throws IOException {
        super(in, new Inflater(true), size);
        if (!header(true)) throw new EOFException();
        // The header may have been read along with data.
        inf.setInput(buf, len - spare, spare);
    }

    /** The next raw byte, first from what is left in buf. */
    private int raw() throws IOException {
        if (spare == 0) {
            int n = in.read(buf, 0, buf.length);
            if (n <= 0) return -1;
            len = spare = n;
        }
        return buf[len - spare--] & 255;
    }

    private int need() throws IOException {
        int c = raw();
        if (c < 0) throw new EOFException();
        return c;
    }

    private boolean header(boolean first) throws IOException {
        int a = raw();
        if (a < 0) return false;
        if ((need() << 8 | a) != 0x8b1f) {
            // Rubbish behind a complete member is ignored, as gzip does.
            if (!first) return false;
            throw new ZipException("Not in GZIP format");
        }
        if (need() != 8) throw new ZipException("Unsupported compression method");
        int flags = need();
        for (int i = 0; i < 6; i++) need();
        if ((flags & 4) != 0) for (int n = need() | need() << 8; n > 0; n--) need();
        if ((flags & 8) != 0) while (need() != 0) {}
        if ((flags & 16) != 0) while (need() != 0) {}
        if ((flags & 2) != 0) {
            need();
            need();
        }
        return true;
    }

    private long number() throws IOException {
        return need() | need() << 8 | need() << 16 | (long) need() << 24;
    }

    public int read(byte[] b, int off, int n) throws IOException {
        while (!eos) {
            int r = super.read(b, off, n);
            if (r > 0) crc.update(b, off, r);
            if (r >= 0) return r;
            spare = inf.getRemaining();
            if (number() != crc.getValue() || number() != (inf.getBytesWritten() & 0xffffffffL)) {
                throw new ZipException("Corrupt GZIP trailer");
            }
            // Only look for another member if there is something: a server may keep the line open.
            if (spare == 0 && in.available() <= 0 || !header(false)) {
                eos = true;
                break;
            }
            crc.reset();
            inf.reset();
            inf.setInput(buf, len - spare, spare);
        }
        return -1;
    }
}

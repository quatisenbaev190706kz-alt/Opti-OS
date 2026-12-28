package java.util.zip;

/** The state is in the VM, see streams.rs. */
public class Inflater {
    private final boolean raw;

    public Inflater() {
        this(false);
    }

    /** @param raw without the zlib header and checksum */
    public Inflater(boolean raw) {
        this.raw = raw;
        begin(raw);
    }

    private native void begin(boolean raw);
    /** -1 if the data is damaged */
    private native int step(byte[] b, int off, int len);
    public native void setInput(byte[] b, int off, int len);
    public native int getRemaining();
    public native boolean finished();
    public native long getBytesRead();
    public native long getBytesWritten();
    public native void end();

    public void setInput(byte[] b) {
        setInput(b, 0, b.length);
    }

    public int inflate(byte[] b) throws DataFormatException {
        return inflate(b, 0, b.length);
    }

    public int inflate(byte[] b, int off, int len) throws DataFormatException {
        int n = step(b, off, len);
        if (n < 0) throw new DataFormatException("invalid compressed data");
        return n;
    }

    public boolean needsInput() {
        return getRemaining() == 0 && !finished();
    }

    public boolean needsDictionary() {
        return false;
    }

    public int getTotalIn() {
        return (int) getBytesRead();
    }

    public int getTotalOut() {
        return (int) getBytesWritten();
    }

    public void reset() {
        begin(raw);
    }
}

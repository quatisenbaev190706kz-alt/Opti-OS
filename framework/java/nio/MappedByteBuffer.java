package java.nio;

/** A copy of a part of a file. */
public class MappedByteBuffer extends ByteBuffer {
    public MappedByteBuffer(byte[] v, boolean readOnly) {
        super(v, 0, v.length, readOnly, true);
    }

    public final MappedByteBuffer load() {
        return this;
    }

    public final boolean isLoaded() {
        return true;
    }

    public final MappedByteBuffer force() {
        return this;
    }
}

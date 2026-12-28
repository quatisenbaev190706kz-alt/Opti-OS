package java.nio.channels;

public interface WritableByteChannel extends Channel {
    int write(java.nio.ByteBuffer b) throws java.io.IOException;
}

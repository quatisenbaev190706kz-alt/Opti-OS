package java.nio.channels;

public interface ReadableByteChannel extends Channel {
    int read(java.nio.ByteBuffer b) throws java.io.IOException;
}

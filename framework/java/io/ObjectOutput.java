package java.io;

public interface ObjectOutput extends DataOutput, AutoCloseable {
    void writeObject(Object o) throws IOException;
    void flush() throws IOException;
    void close() throws IOException;
}

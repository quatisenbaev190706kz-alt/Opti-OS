package java.io;

public abstract class FilterReader extends Reader {
    protected Reader in;

    protected FilterReader(Reader in) {
        this.in = in;
    }

    public int read() throws IOException {
        return in.read();
    }

    public int read(char[] b, int off, int len) throws IOException {
        return in.read(b, off, len);
    }

    public boolean ready() throws IOException {
        return in.ready();
    }

    public void close() throws IOException {
        in.close();
    }
}

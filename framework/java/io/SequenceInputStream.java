package java.io;

import java.util.Enumeration;

public class SequenceInputStream extends InputStream {
    private final Enumeration<? extends InputStream> rest;
    private InputStream in;

    public SequenceInputStream(Enumeration<? extends InputStream> e) {
        rest = e;
        in = e.hasMoreElements() ? e.nextElement() : null;
    }

    public SequenceInputStream(InputStream a, InputStream b) {
        this(java.util.Collections.enumeration(java.util.Arrays.asList(a, b)));
    }

    private void next() throws IOException {
        in.close();
        in = rest.hasMoreElements() ? rest.nextElement() : null;
    }

    public int read() throws IOException {
        for (; in != null; next()) {
            int v = in.read();
            if (v >= 0) return v;
        }
        return -1;
    }

    public int read(byte[] b, int off, int len) throws IOException {
        if (len == 0) return 0;
        for (; in != null; next()) {
            int n = in.read(b, off, len);
            if (n > 0) return n;
        }
        return -1;
    }

    public int available() throws IOException {
        return in == null ? 0 : in.available();
    }

    public void close() throws IOException {
        while (in != null) next();
    }
}

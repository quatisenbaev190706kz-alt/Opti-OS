package java.io;

import java.util.Arrays;

public class BufferedReader extends Reader {
    private final Reader in;
    private char[] buf;
    private int pos, count, mark = -1, limit;
    /** The last line ended with \r; a \n right behind belongs to it. */
    private boolean skipNewline;

    public BufferedReader(Reader in) {
        this(in, 8192);
    }

    public BufferedReader(Reader in, int size) {
        super(in);
        if (size <= 0) throw new IllegalArgumentException("size <= 0");
        this.in = in;
        buf = new char[size];
    }

    private void open() throws IOException {
        if (buf == null) throw new IOException("Stream closed");
    }

    private boolean fill() throws IOException {
        if (mark >= 0 && pos - mark >= limit) mark = -1;
        int from = mark >= 0 ? mark : pos;
        System.arraycopy(buf, from, buf, 0, count - from);
        count -= from;
        pos -= from;
        if (mark >= 0) mark = 0;
        if (count == buf.length) buf = Arrays.copyOf(buf, buf.length * 2);
        int n = in.read(buf, count, buf.length - count);
        if (n <= 0) return false;
        count += n;
        return true;
    }

    /** Makes sure that there is a character at pos. */
    private boolean more() throws IOException {
        while (true) {
            if (pos >= count && !fill()) return false;
            if (!skipNewline) return true;
            skipNewline = false;
            if (buf[pos] != '\n') return true;
            pos++;
        }
    }

    public int read() throws IOException {
        synchronized (lock) {
            open();
            return more() ? buf[pos++] : -1;
        }
    }

    public int read(char[] b, int off, int len) throws IOException {
        InputStream.opti$check(b.length, off, len);
        synchronized (lock) {
            open();
            if (len == 0) return 0;
            int n = 0;
            while (n < len && (n == 0 || pos < count || in.ready())) {
                if (!more()) break;
                int k = Math.min(len - n, count - pos);
                System.arraycopy(buf, pos, b, off + n, k);
                pos += k;
                n += k;
            }
            return n == 0 ? -1 : n;
        }
    }

    public String readLine() throws IOException {
        synchronized (lock) {
            open();
            if (!more()) return null;
            StringBuilder s = null;
            while (true) {
                int i = pos;
                while (i < count && buf[i] != '\n' && buf[i] != '\r') i++;
                String part = new String(buf, pos, i - pos);
                boolean end = i < count;
                pos = end ? i + 1 : i;
                if (end) {
                    skipNewline = buf[i] == '\r';
                    return s == null ? part : s.append(part).toString();
                }
                if (s == null) s = new StringBuilder();
                s.append(part);
                if (!fill()) return s.toString();
            }
        }
    }

    public boolean ready() throws IOException {
        synchronized (lock) {
            open();
            return pos < count || in.ready();
        }
    }

    public boolean markSupported() {
        return true;
    }

    public void mark(int limit) throws IOException {
        if (limit < 0) throw new IllegalArgumentException("Read-ahead limit < 0");
        synchronized (lock) {
            open();
            if (skipNewline) more();
            this.limit = limit;
            mark = pos;
        }
    }

    public void reset() throws IOException {
        synchronized (lock) {
            open();
            if (mark < 0) throw new IOException("Mark invalid");
            pos = mark;
        }
    }

    public void close() throws IOException {
        synchronized (lock) {
            if (buf == null) return;
            buf = null;
            in.close();
        }
    }
}

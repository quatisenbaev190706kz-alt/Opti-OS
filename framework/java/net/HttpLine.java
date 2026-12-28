package java.net;

import java.io.EOFException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import opti.Net;

/** A connection to an HTTP server; it is kept for the next request if the server agrees. */
final class HttpLine {
    private static final int MAX_IDLE = 6;
    private static final int MAX_LINE = 64 * 1024;
    private static final ArrayList<HttpLine> idle = new ArrayList<HttpLine>();

    final String key;
    final Net net;
    /** It has served another request before. */
    boolean used;
    private long since;
    private final byte[] buf = new byte[8192];
    private int pos, count;
    int timeout;

    private HttpLine(String key, Net net) {
        this.key = key;
        this.net = net;
    }

    private static long now() {
        return System.nanoTime() / 1000000;
    }

    /** @param maxIdle how long the connection may have been idle, ms; 0 for a new one */
    static HttpLine get(URL u, int connectTimeout, int readTimeout, int maxIdle) throws IOException {
        String host = IDN.toASCII(u.getHost());
        int port = u.getPort() < 0 ? u.getDefaultPort() : u.getPort();
        String key = u.getProtocol() + "://" + host.toLowerCase() + ":" + port;
        HttpLine l;
        while ((l = take(key, maxIdle)) != null) {
            // Anything to read while nothing was asked: the server has hung up.
            // Without a network the connection would only fail after a long wait.
            if (!l.net.ready() && Net.online()) {
                l.used = true;
                l.timeout = readTimeout;
                return l;
            }
            l.net.end();
        }
        Net n = Net.tcp(host, port, connectTimeout);
        try {
            if (u.getProtocol().equals("https")) n.startTls(host, readTimeout > 0 ? readTimeout : connectTimeout);
        } catch (IOException e) {
            n.end();
            throw e;
        }
        l = new HttpLine(key, n);
        l.timeout = readTimeout;
        return l;
    }

    private static HttpLine take(String key, int maxIdle) {
        synchronized (idle) {
            for (int i = idle.size() - 1; i >= 0; i--) {
                HttpLine l = idle.get(i);
                if (now() - l.since > 60000) {
                    idle.remove(i);
                    l.net.end();
                } else if (l.key.equals(key) && now() - l.since < maxIdle) {
                    return idle.remove(i);
                }
            }
        }
        return null;
    }

    void keep() {
        // Bytes nobody asked for: do not trust it with the next request.
        if (pos < count) {
            net.end();
            return;
        }
        since = now();
        synchronized (idle) {
            idle.add(this);
            if (idle.size() > MAX_IDLE) idle.remove(0).net.end();
        }
    }

    /** One byte more in the buffer, or false at the end. */
    private boolean fill() throws IOException {
        if (pos < count) return true;
        pos = 0;
        count = Math.max(0, net.read(buf, 0, buf.length, timeout));
        return count > 0;
    }

    /** Null if the connection ended before the first byte. */
    String readLine() throws IOException {
        java.io.ByteArrayOutputStream b = null;
        while (true) {
            if (!fill()) {
                if (b == null) return null;
                throw new EOFException("unexpected end of stream");
            }
            int i = pos;
            while (i < count && buf[i] != '\n') i++;
            if (b == null) b = new java.io.ByteArrayOutputStream(Math.max(64, i - pos));
            b.write(buf, pos, i - pos);
            boolean end = i < count;
            pos = end ? i + 1 : i;
            if (b.size() > MAX_LINE) throw new ProtocolException("header line too long");
            if (end) {
                String s = new String(b.toByteArray(), StandardCharsets.UTF_8);
                return s.endsWith("\r") ? s.substring(0, s.length() - 1) : s;
            }
        }
    }

    int read(byte[] b, int off, int len) throws IOException {
        // Large reads go past the buffer.
        if (pos >= count && len >= buf.length) return net.read(b, off, len, timeout);
        if (!fill()) return -1;
        int n = Math.min(len, count - pos);
        System.arraycopy(buf, pos, b, off, n);
        pos += n;
        return n;
    }

    /** Skips n bytes if they are here already. */
    boolean skip(long n) {
        if (n > count - pos) return false;
        pos += n;
        return true;
    }

    int waiting() {
        return pos < count ? count - pos : net.ready() ? 1 : 0;
    }
}

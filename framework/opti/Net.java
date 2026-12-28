package opti;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLHandshakeException;

/**
 * A connection of opti-net, which holds the network for all apps; the native
 * part is crates/dexvm/src/net.rs. Methods wait only for their own thread.
 */
public final class Net {
    private static final int TCP = 0, UDP = 1, RESOLVE = 2, WATCH = 3;
    // What the native methods return instead of a count.
    private static final int END = -1, TIMEOUT = -2, CLOSED = -4;
    // Reasons from optikit::proto.
    private static final int DENIED = 0, OFFLINE = 1, UNKNOWN_HOST = 2, REFUSED = 3, TIMED_OUT = 4;

    private boolean closed;

    private Net() {}

    private native void open(String host, int port, int kind, int timeout);
    private native int answer();
    private native String text();
    private native boolean secure(String host);
    private native int handshake(long end);
    private native int read(byte[] b, int off, int len, long end);
    private native int write(byte[] b, int off, int len);
    private native int flush();
    /** The next report on the network; null when the time is up, "" if there will be none. */
    public native String report(long end);
    /** TLSv1.2, TLSv1.3 or NONE. */
    public native String protocol();
    /** Whether a read would not wait. */
    public native boolean ready();
    public native void endOutput();
    private native void close();

    private static long end(int timeout) {
        return timeout <= 0 ? 0 : System.nanoTime() / 1000000 + timeout;
    }

    private static void offMain() {
        if (Host.width > 0 && !android.os.StrictMode.opti$network() && android.os.Looper.getMainLooper().isCurrentThread()) {
            throw new android.os.NetworkOnMainThreadException();
        }
    }

    private static Net ask(String host, int port, int kind, int timeout) throws IOException {
        offMain();
        if (host == null || host.isEmpty()) throw new UnknownHostException("host is empty");
        Net n = new Net();
        n.open(host, port, kind, timeout);
        if (n.answer() == 0) return n;
        String s = n.text();
        n.end();
        int tab = s.indexOf('\t');
        if (tab < 0) {
            if (kind != RESOLVE) throw new SocketException(s);
            n.addresses = s;
            return n;
        }
        String why = s.substring(tab + 1), to = host + " (port " + port + ")";
        switch (Integer.parseInt(s.substring(0, tab))) {
            case DENIED: throw new SecurityException(why);
            case OFFLINE:
            case UNKNOWN_HOST: throw new UnknownHostException("Unable to resolve host \"" + host + "\": " + why);
            case REFUSED: throw new ConnectException("Failed to connect to " + to + ": " + why);
            case TIMED_OUT: throw new SocketTimeoutException("failed to connect to " + to + (timeout > 0 ? " after " + timeout + "ms" : ""));
            default: throw new SocketException(why);
        }
    }

    private String addresses;

    /** @param timeout in ms, 0 for the usual one */
    public static Net tcp(String host, int port, int timeout) throws IOException {
        return ask(host, port, TCP, timeout);
    }

    public static Net udp(String host, int port) throws IOException {
        return ask(host, port, UDP, 0);
    }

    public static String[] resolve(String host) throws IOException {
        return ask(host, 0, RESOLVE, 0).addresses.split(" ");
    }

    /** Whether there is a network now. */
    public static boolean online() {
        Net n = watch();
        String s = n.report(end(1000));
        n.end();
        return s != null && s.startsWith("3\t");
    }

    /** Only for report(). */
    public static Net watch() {
        Net n = new Net();
        n.open("", 0, WATCH, 0);
        return n;
    }

    /** The address of the other side. */
    public String address() {
        return text();
    }

    /** Starts TLS and checks that the other side is host. */
    public void startTls(String host, int timeout) throws IOException {
        offMain();
        if (!secure(host)) throw new SSLException("not a host name: " + host);
        int r = handshake(end(timeout));
        if (r == TIMEOUT) throw new SocketTimeoutException("SSL handshake timed out");
        if (r < 0) throw new SSLHandshakeException(r == CLOSED ? "Socket closed" : text());
    }

    private int check(int r) throws IOException {
        if (r == TIMEOUT) throw new SocketTimeoutException("Read timed out");
        if (r < END) throw new SocketException(r == CLOSED ? "Socket closed" : text());
        return r;
    }

    public int read(byte[] b, int off, int len, int timeout) throws IOException {
        offMain();
        return check(read(b, off, len, end(timeout)));
    }

    public void send(byte[] b, int off, int len) throws IOException {
        offMain();
        do {
            int n = check(write(b, off, len));
            off += n;
            len -= n;
        } while (len > 0);
        check(flush());
    }

    public void end() {
        if (closed) return;
        closed = true;
        close();
    }

    public boolean isClosed() {
        return closed;
    }
}

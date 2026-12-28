package java.net;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.zip.GZIPInputStream;

/** The HTTP/1.1 client behind HttpURLConnection: redirects, gzip, reuse of connections. */
final class Http {
    private static final int MAX_REDIRECTS = 20;
    private static final String GONE = "unexpected end of stream";

    private final HttpURLConnection c;
    private HttpLine line;
    /** collects a body whose length nobody has told us */
    private ByteArrayOutputStream body;
    private OutputStream out;
    private boolean streaming, asked;
    private IOException failure;
    /** names and values in turn, the status line first with the name null */
    ArrayList<String> answer = new ArrayList<String>();
    private InputStream in;
    /** in without gzip; from the head of the answer on it looks after the connection */
    private HttpBody raw;

    Http(HttpURLConnection c) {
        this.c = c;
    }

    private boolean idempotent() {
        return !c.method.equals("POST") && !c.method.equals("PATCH");
    }

    void connect() throws IOException {
        if (c.connected) return;
        dial(idempotent() ? 60000 : 5000);
        c.connected = true;
    }

    private void dial(int maxIdle) throws IOException {
        if (c.url.getHost().isEmpty()) throw new UnknownHostException("no host in " + c.url);
        line = HttpLine.get(c.url, c.getConnectTimeout(), c.getReadTimeout(), maxIdle);
    }

    // --- request ---

    /** The part of the URL for the server. Other alphabets and blanks are escaped. */
    private static String path(URL u) {
        String f = u.getFile();
        if (!f.startsWith("/")) f = "/" + f;
        StringBuilder b = new StringBuilder();
        for (byte v : f.getBytes(StandardCharsets.UTF_8)) {
            if (v > 32 && v < 127) b.append((char) v);
            else b.append('%').append("0123456789ABCDEF".charAt(v >> 4 & 15)).append("0123456789ABCDEF".charAt(v & 15));
        }
        return b.toString();
    }

    private void sendHead(long length, boolean chunked) throws IOException {
        StringBuilder b = new StringBuilder();
        b.append(c.method).append(' ').append(path(c.url)).append(" HTTP/1.1\r\n");
        ArrayList<String> r = c.opti$request;
        for (int i = 0; i < r.size(); i += 2) {
            String n = r.get(i);
            // The framing is ours.
            if (n.equalsIgnoreCase("Content-Length") || n.equalsIgnoreCase("Transfer-Encoding")) continue;
            b.append(n).append(": ").append(r.get(i + 1)).append("\r\n");
        }
        URL u = c.url;
        header(b, "Host", IDN.toASCII(u.getHost()) + (u.getPort() < 0 || u.getPort() == u.getDefaultPort() ? "" : ":" + u.getPort()));
        header(b, "User-Agent", System.getProperty("http.agent"));
        header(b, "Connection", "Keep-Alive");
        header(b, "Accept-Encoding", "gzip");
        if (c.ifModifiedSince > 0) header(b, "If-Modified-Since", date(c.ifModifiedSince));
        if (chunked) b.append("Transfer-Encoding: chunked\r\n");
        else if (length >= 0) b.append("Content-Length: ").append(length).append("\r\n");
        if (chunked || length >= 0) header(b, "Content-Type", "application/x-www-form-urlencoded");
        byte[] v = b.append("\r\n").toString().getBytes(StandardCharsets.UTF_8);
        line.net.send(v, 0, v.length);
    }

    private void header(StringBuilder b, String name, String value) {
        if (c.getRequestProperty(name) == null) b.append(name).append(": ").append(value).append("\r\n");
    }

    private static String two(long v) {
        return v < 10 ? "0" + v : "" + v;
    }

    static String date(long ms) {
        long s = ms / 1000, days = s / 86400, t = s % 86400;
        // As in URLConnection.opti$date, the other way round.
        long z = days + 719468, era = z / 146097, doe = z - era * 146097;
        long yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365, doy = doe - (365 * yoe + yoe / 4 - yoe / 100);
        long mp = (5 * doy + 2) / 153, d = doy - (153 * mp + 2) / 5 + 1, m = mp < 10 ? mp + 2 : mp - 10;
        long y = yoe + era * 400 + (m <= 1 ? 1 : 0);
        return "ThuFriSatSunMonTueWed".substring((int) (days % 7) * 3).substring(0, 3) + ", " + two(d) + " "
            + "JanFebMarAprMayJunJulAugSepOctNovDec".substring((int) m * 3).substring(0, 3) + " " + y + " "
            + two(t / 3600) + ":" + two(t / 60 % 60) + ":" + two(t % 60) + " GMT";
    }

    OutputStream output() throws IOException {
        if (!c.doOutput) throw new ProtocolException("cannot write to a URLConnection if doOutput=false - call setDoOutput(true)");
        if (asked) throw new ProtocolException("cannot write request body after response has been read");
        if (out != null) return out;
        if (c.method.equals("GET")) c.method = "POST";
        if (c.method.equals("HEAD") || c.method.equals("TRACE")) throw new ProtocolException(c.method + " does not support writing");
        connect();
        if (c.fixedContentLengthLong >= 0) {
            streaming = true;
            sendHead(c.fixedContentLengthLong, false);
            out = new Fixed(c.fixedContentLengthLong);
        } else if (c.chunkLength > 0) {
            streaming = true;
            sendHead(-1, true);
            out = new Chunked(c.chunkLength);
        } else {
            out = body = new ByteArrayOutputStream();
        }
        return out;
    }

    private class Fixed extends OutputStream {
        long left;

        Fixed(long n) {
            left = n;
        }

        public void write(int b) throws IOException {
            write(new byte[] {(byte) b}, 0, 1);
        }

        public void write(byte[] b, int off, int len) throws IOException {
            if (len > left) throw new ProtocolException("expected " + left + " bytes but received " + len);
            line.net.send(b, off, len);
            left -= len;
        }

        public void close() throws IOException {
            if (left > 0) throw new ProtocolException(GONE);
        }
    }

    private class Chunked extends OutputStream {
        private final byte[] buf;
        private int n;
        private boolean ended;

        Chunked(int size) {
            buf = new byte[size];
        }

        public void write(int b) throws IOException {
            write(new byte[] {(byte) b}, 0, 1);
        }

        public void write(byte[] b, int off, int len) throws IOException {
            if (ended) throw new IOException("closed");
            while (len > 0) {
                int k = Math.min(len, buf.length - n);
                System.arraycopy(b, off, buf, n, k);
                n += k;
                off += k;
                len -= k;
                if (n == buf.length) flush();
            }
        }

        public void flush() throws IOException {
            if (n == 0) return;
            ByteArrayOutputStream b = new ByteArrayOutputStream(n + 16);
            b.write((Integer.toHexString(n) + "\r\n").getBytes());
            b.write(buf, 0, n);
            b.write("\r\n".getBytes());
            n = 0;
            line.net.send(b.toByteArray(), 0, b.size());
        }

        public void close() throws IOException {
            if (ended) return;
            flush();
            ended = true;
            byte[] b = "0\r\n\r\n".getBytes();
            line.net.send(b, 0, b.length);
        }
    }

    // --- answer ---

    /** Sends the request if that has not happened yet and reads the head of the answer. */
    void ask() throws IOException {
        if (failure != null) throw failure;
        if (asked) return;
        try {
            connect();
            if (out != null) out.close();
            for (int n = 0; ; n++) {
                exchange();
                if (!redirected()) break;
                if (n == MAX_REDIRECTS) throw new ProtocolException("Too many redirects: " + (n + 1));
                in.close();
                dial(60000);
            }
            asked = true;
        } catch (IOException e) {
            failure = e;
            disconnect();
            throw e;
        }
    }

    private void exchange() throws IOException {
        while (true) {
            raw = null;
            try {
                if (!streaming) {
                    byte[] b = body == null ? null : body.toByteArray();
                    boolean empty = b == null && !c.method.equals("POST") && !c.method.equals("PUT") && !c.method.equals("PATCH");
                    sendHead(b != null ? b.length : empty ? -1 : 0, false);
                    if (b != null && b.length > 0) line.net.send(b, 0, b.length);
                }
                if (readHead()) return;
                throw new IOException(GONE + " on " + line.key);
            } catch (SocketTimeoutException e) {
                throw e;
            } catch (IOException e) {
                disconnect();
                // The server may have hung up just as we asked. Nothing has come, so ask again on a new connection.
                if (!line.used || !answer.isEmpty() || streaming || !idempotent()) throw e;
                dial(0);
            }
        }
    }

    /** False if the connection ended without an answer. */
    private boolean readHead() throws IOException {
        String s;
        do {
            answer.clear();
            s = line.readLine();
            if (s == null) return false;
            String[] f = s.split(" ", 3);
            if (!f[0].startsWith("HTTP/1.") || f.length < 2 || f[1].length() != 3) throw new ProtocolException("Unexpected status line: " + s);
            try {
                c.responseCode = Integer.parseInt(f[1]);
            } catch (NumberFormatException e) {
                throw new ProtocolException("Unexpected status line: " + s);
            }
            c.responseMessage = f.length > 2 ? f[2] : "";
            answer.add(null);
            answer.add(s);
            for (String h = line.readLine(); h == null || !h.isEmpty(); h = line.readLine()) {
                if (h == null) throw new ProtocolException(GONE);
                if (answer.size() > 1000) throw new ProtocolException("too many headers");
                int colon = h.indexOf(':');
                if (colon <= 0) continue;
                answer.add(h.substring(0, colon).trim());
                answer.add(h.substring(colon + 1).trim());
            }
            // 1xx: the answer proper is still to come.
        } while (c.responseCode < 200 && c.responseCode != 101);

        int code = c.responseCode;
        String te = header("Transfer-Encoding"), length = header("Content-Length"), con = header("Connection");
        boolean keep = con == null ? !answer.get(1).startsWith("HTTP/1.0") : !con.toLowerCase().contains("close");
        boolean none = c.method.equals("HEAD") || code == 204 || code == 304;
        boolean chunked = te != null && te.toLowerCase().contains("chunked");
        long n = -1;
        try {
            if (length != null) n = Math.max(-1, Long.parseLong(length));
        } catch (NumberFormatException e) {
            keep = false;
        }
        in = raw = new HttpBody(line, none ? 0 : n, !none && chunked, keep);
        if (!none && n != 0 && c.getRequestProperty("Accept-Encoding") == null && "gzip".equalsIgnoreCase(header("Content-Encoding"))) {
            // The app did not ask for this and need not know.
            in = new GZIPInputStream(in);
            for (int i = answer.size() - 2; i > 0; i -= 2) {
                String h = answer.get(i);
                if (!h.equalsIgnoreCase("Content-Encoding") && !h.equalsIgnoreCase("Content-Length")) continue;
                answer.remove(i);
                answer.remove(i);
            }
        }
        return true;
    }

    String header(String name) {
        return URLConnection.opti$last(answer, name);
    }

    private boolean redirected() throws IOException {
        int code = c.responseCode;
        String to = header("Location");
        if (!c.instanceFollowRedirects || to == null || streaming) return false;
        boolean get = c.method.equals("GET") || c.method.equals("HEAD");
        if (code < 300 || code > 303 && code != 307 && code != 308 || code > 303 && !get) return false;
        URL u;
        try {
            u = new URL(c.url, to);
        } catch (MalformedURLException e) {
            return false;
        }
        // Not from https to http or back, as on Android.
        if (!u.getProtocol().equals(c.url.getProtocol())) return false;
        if (!get) {
            c.method = "GET";
            body = null;
            c.opti$request = without("Content-Type");
        }
        // A password is for the server it was meant for.
        if (!u.getAuthority().equalsIgnoreCase(c.url.getAuthority())) {
            c.opti$request = without("Authorization");
            c.opti$request = without("Cookie");
        }
        c.url = u;
        return true;
    }

    private ArrayList<String> without(String name) {
        ArrayList<String> l = new ArrayList<String>();
        for (int i = 0; i < c.opti$request.size(); i += 2) {
            if (c.opti$request.get(i).equalsIgnoreCase(name)) continue;
            l.add(c.opti$request.get(i));
            l.add(c.opti$request.get(i + 1));
        }
        return l;
    }

    InputStream input() throws IOException {
        if (!c.doInput) throw new ProtocolException("This protocol does not support input");
        ask();
        if (c.responseCode >= 400) throw new FileNotFoundException(c.url.toString());
        return in;
    }

    InputStream error() {
        return asked && c.responseCode >= 400 ? in : null;
    }

    void disconnect() {
        if (raw != null) raw.close();
        else if (line != null) line.net.end();
    }
}

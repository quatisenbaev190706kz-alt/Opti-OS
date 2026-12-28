package java.net;

import java.io.IOException;
import java.io.InputStream;

/** The body of an answer. When it has been read to the end, its connection is free again. */
final class HttpBody extends InputStream {
    private HttpLine line;
    private final boolean chunked, reusable;
    /** bytes to come in this chunk or at all; -1 until the connection ends */
    private long left;
    private boolean first = true, closed;

    HttpBody(HttpLine line, long length, boolean chunked, boolean reusable) {
        this.line = line;
        this.left = chunked ? 0 : length;
        this.chunked = chunked;
        this.reusable = reusable && (chunked || length >= 0);
        if (!chunked && length == 0) finish();
    }

    private void finish() {
        HttpLine l = line;
        line = null;
        if (l == null) return;
        if (reusable) l.keep();
        else l.net.end();
    }

    private void drop() {
        if (line != null) line.net.end();
        line = null;
    }

    private void nextChunk() throws IOException {
        if (!first && !"".equals(line.readLine())) throw new ProtocolException("expected the end of a chunk");
        first = false;
        String s = line.readLine();
        if (s == null) throw new ProtocolException("unexpected end of stream");
        int semicolon = s.indexOf(';');
        try {
            left = Long.parseLong((semicolon < 0 ? s : s.substring(0, semicolon)).trim(), 16);
        } catch (NumberFormatException e) {
            throw new ProtocolException("Expected a hex chunk size but was " + s);
        }
        if (left < 0) throw new ProtocolException("negative chunk size");
        if (left == 0) {
            // Headers after the body.
            for (s = line.readLine(); s != null && !s.isEmpty(); s = line.readLine()) {}
            finish();
        }
    }

    public int read(byte[] b, int off, int len) throws IOException {
        if (closed) throw new IOException("stream closed");
        if (len == 0) return 0;
        if (line == null) return -1;
        try {
            if (chunked && left == 0) nextChunk();
            if (line == null) return -1;
            int n = line.read(b, off, left < 0 ? len : (int) Math.min(len, left));
            if (n < 0) {
                if (left >= 0) throw new ProtocolException("unexpected end of stream");
                finish();
                return -1;
            }
            if (left > 0) left -= n;
            if (left == 0 && !chunked) finish();
            return n;
        } catch (SocketTimeoutException e) {
            // Trying again is allowed.
            throw e;
        } catch (IOException e) {
            drop();
            throw e;
        }
    }

    public int read() throws IOException {
        byte[] b = new byte[1];
        return read(b, 0, 1) < 0 ? -1 : b[0] & 255;
    }

    public int available() throws IOException {
        if (closed) throw new IOException("stream closed");
        if (line == null || chunked && left == 0) return 0;
        return left < 0 ? line.waiting() : (int) Math.min(left, line.waiting());
    }

    /** The rest is not worth waiting for: a new connection is cheaper. */
    public void close() {
        closed = true;
        if (line != null && !chunked && left >= 0 && line.skip(left)) finish();
        else drop();
    }
}

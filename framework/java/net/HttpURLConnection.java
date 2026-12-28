package java.net;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The client itself is Http. */
public abstract class HttpURLConnection extends URLConnection {
    public static final int HTTP_OK = 200;
    public static final int HTTP_CREATED = 201;
    public static final int HTTP_ACCEPTED = 202;
    public static final int HTTP_NOT_AUTHORITATIVE = 203;
    public static final int HTTP_NO_CONTENT = 204;
    public static final int HTTP_RESET = 205;
    public static final int HTTP_PARTIAL = 206;
    public static final int HTTP_MULT_CHOICE = 300;
    public static final int HTTP_MOVED_PERM = 301;
    public static final int HTTP_MOVED_TEMP = 302;
    public static final int HTTP_SEE_OTHER = 303;
    public static final int HTTP_NOT_MODIFIED = 304;
    public static final int HTTP_USE_PROXY = 305;
    public static final int HTTP_BAD_REQUEST = 400;
    public static final int HTTP_UNAUTHORIZED = 401;
    public static final int HTTP_PAYMENT_REQUIRED = 402;
    public static final int HTTP_FORBIDDEN = 403;
    public static final int HTTP_NOT_FOUND = 404;
    public static final int HTTP_BAD_METHOD = 405;
    public static final int HTTP_NOT_ACCEPTABLE = 406;
    public static final int HTTP_PROXY_AUTH = 407;
    public static final int HTTP_CLIENT_TIMEOUT = 408;
    public static final int HTTP_CONFLICT = 409;
    public static final int HTTP_GONE = 410;
    public static final int HTTP_LENGTH_REQUIRED = 411;
    public static final int HTTP_PRECON_FAILED = 412;
    public static final int HTTP_ENTITY_TOO_LARGE = 413;
    public static final int HTTP_REQ_TOO_LONG = 414;
    public static final int HTTP_UNSUPPORTED_TYPE = 415;
    public static final int HTTP_INTERNAL_ERROR = 500;
    public static final int HTTP_SERVER_ERROR = 500;
    public static final int HTTP_NOT_IMPLEMENTED = 501;
    public static final int HTTP_BAD_GATEWAY = 502;
    public static final int HTTP_UNAVAILABLE = 503;
    public static final int HTTP_GATEWAY_TIMEOUT = 504;
    public static final int HTTP_VERSION = 505;

    private static final String METHODS = " GET POST HEAD OPTIONS PUT DELETE TRACE PATCH ";
    private static boolean followRedirects = true;

    protected String method = "GET";
    protected int responseCode = -1, chunkLength = -1, fixedContentLength = -1;
    protected long fixedContentLengthLong = -1;
    protected String responseMessage;
    protected boolean instanceFollowRedirects = followRedirects;

    protected HttpURLConnection(URL url) {
        super(url);
    }

    private final Http http = new Http(this);

    public void connect() throws IOException {
        http.connect();
    }

    public void disconnect() {
        http.disconnect();
    }

    /** opti-net takes care of proxies. */
    public boolean usingProxy() {
        return false;
    }

    public OutputStream getOutputStream() throws IOException {
        return http.output();
    }

    public InputStream getInputStream() throws IOException {
        return http.input();
    }

    private ArrayList<String> answer() {
        try {
            http.ask();
        } catch (IOException e) {
            // getInputStream says it.
        }
        return http.answer;
    }

    public String getHeaderField(String name) {
        return opti$last(answer(), name);
    }

    public String getHeaderField(int i) {
        return i < 0 || i * 2 >= answer().size() ? null : http.answer.get(i * 2 + 1);
    }

    public String getHeaderFieldKey(int i) {
        return i < 0 || i * 2 >= answer().size() ? null : http.answer.get(i * 2);
    }

    public Map<String, List<String>> getHeaderFields() {
        return opti$map(answer());
    }

    public static void setFollowRedirects(boolean on) {
        followRedirects = on;
    }

    public static boolean getFollowRedirects() {
        return followRedirects;
    }

    public void setInstanceFollowRedirects(boolean on) {
        instanceFollowRedirects = on;
    }

    public boolean getInstanceFollowRedirects() {
        return instanceFollowRedirects;
    }

    public void setRequestMethod(String m) throws ProtocolException {
        if (connected) throw new ProtocolException("Can't reset method: already connected");
        if (m == null || m.isEmpty() || !METHODS.contains(" " + m + " ")) throw new ProtocolException("Invalid HTTP method: " + m);
        method = m;
    }

    public String getRequestMethod() {
        return method;
    }

    public void setFixedLengthStreamingMode(int length) {
        setFixedLengthStreamingMode((long) length);
    }

    public void setFixedLengthStreamingMode(long length) {
        opti$before();
        if (chunkLength > 0) throw new IllegalStateException("Already in chunked mode");
        if (length < 0) throw new IllegalArgumentException("contentLength < 0");
        fixedContentLengthLong = length;
        fixedContentLength = (int) Math.min(length, Integer.MAX_VALUE);
    }

    public void setChunkedStreamingMode(int length) {
        opti$before();
        if (fixedContentLengthLong >= 0) throw new IllegalStateException("Already in fixed-length mode");
        chunkLength = length > 0 ? length : 4096;
    }

    public int getResponseCode() throws IOException {
        http.ask();
        return responseCode;
    }

    public String getResponseMessage() throws IOException {
        getResponseCode();
        return responseMessage;
    }

    public InputStream getErrorStream() {
        return http.error();
    }
}

package java.net;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public abstract class URLConnection {
    protected URL url;
    protected boolean doInput = true, doOutput, connected, useCaches = true, allowUserInteraction;
    protected long ifModifiedSince;
    private int connectTimeout, readTimeout;
    /** names and values in turn */
    protected ArrayList<String> opti$request = new ArrayList<String>();

    protected URLConnection(URL url) {
        this.url = url;
    }

    public abstract void connect() throws IOException;

    public URL getURL() {
        return url;
    }

    public InputStream getInputStream() throws IOException {
        throw new UnknownServiceException("protocol doesn't support input");
    }

    public OutputStream getOutputStream() throws IOException {
        throw new UnknownServiceException("protocol doesn't support output");
    }

    protected void opti$before() {
        if (connected) throw new IllegalStateException("Already connected");
    }

    public void setConnectTimeout(int ms) {
        if (ms < 0) throw new IllegalArgumentException("timeouts can't be negative");
        connectTimeout = ms;
    }

    public int getConnectTimeout() {
        return connectTimeout;
    }

    public void setReadTimeout(int ms) {
        if (ms < 0) throw new IllegalArgumentException("timeouts can't be negative");
        readTimeout = ms;
    }

    public int getReadTimeout() {
        return readTimeout;
    }

    public void setDoInput(boolean on) {
        opti$before();
        doInput = on;
    }

    public boolean getDoInput() {
        return doInput;
    }

    public void setDoOutput(boolean on) {
        opti$before();
        doOutput = on;
    }

    public boolean getDoOutput() {
        return doOutput;
    }

    public void setUseCaches(boolean on) {
        opti$before();
        useCaches = on;
    }

    public boolean getUseCaches() {
        return useCaches;
    }

    public void setDefaultUseCaches(boolean on) {}

    public void setAllowUserInteraction(boolean on) {
        allowUserInteraction = on;
    }

    public void setIfModifiedSince(long time) {
        opti$before();
        ifModifiedSince = time;
    }

    // --- request ---

    public void addRequestProperty(String name, String value) {
        opti$before();
        if (name == null) throw new NullPointerException("key is null");
        if (value == null) return;
        boolean bad = name.isEmpty() || name.indexOf(':') >= 0 || name.indexOf(' ') >= 0;
        for (int i = 0; i < name.length(); i++) bad |= name.charAt(i) < 32;
        // A line break would let a value add headers of its own.
        for (int i = 0; i < value.length(); i++) bad |= value.charAt(i) < 32 && value.charAt(i) != '\t';
        if (bad) throw new IllegalArgumentException("Illegal character(s) in message header: " + name);
        opti$request.add(name);
        opti$request.add(value);
    }

    public void setRequestProperty(String name, String value) {
        opti$before();
        if (name == null) throw new NullPointerException("key is null");
        for (int i = opti$request.size() - 2; i >= 0; i -= 2) {
            if (!opti$request.get(i).equalsIgnoreCase(name)) continue;
            opti$request.remove(i);
            opti$request.remove(i);
        }
        addRequestProperty(name, value);
    }

    public String getRequestProperty(String name) {
        return opti$last(opti$request, name);
    }

    public Map<String, List<String>> getRequestProperties() {
        opti$before();
        return opti$map(opti$request);
    }

    protected static String opti$last(List<String> l, String name) {
        for (int i = l.size() - 2; i >= 0; i -= 2) {
            String n = l.get(i);
            if (n == null ? name == null : n.equalsIgnoreCase(name)) return l.get(i + 1);
        }
        return null;
    }

    protected static Map<String, List<String>> opti$map(List<String> l) {
        TreeMap<String, List<String>> m = new TreeMap<String, List<String>>(new java.util.Comparator<String>() {
            public int compare(String a, String b) {
                if (a == null || b == null) return a == b ? 0 : a == null ? -1 : 1;
                return a.compareToIgnoreCase(b);
            }
        });
        for (int i = 0; i < l.size(); i += 2) {
            List<String> v = m.get(l.get(i));
            if (v == null) m.put(l.get(i), v = new ArrayList<String>());
            v.add(l.get(i + 1));
        }
        for (Map.Entry<String, List<String>> e : m.entrySet()) e.setValue(Collections.unmodifiableList(e.getValue()));
        return Collections.unmodifiableMap(m);
    }

    // --- answer ---

    public String getHeaderField(String name) {
        return null;
    }

    public String getHeaderField(int i) {
        return null;
    }

    public String getHeaderFieldKey(int i) {
        return null;
    }

    public Map<String, List<String>> getHeaderFields() {
        return Collections.emptyMap();
    }

    public int getHeaderFieldInt(String name, int other) {
        long v = getHeaderFieldLong(name, other);
        return v == (int) v ? (int) v : other;
    }

    public long getHeaderFieldLong(String name, long other) {
        try {
            return Long.parseLong(getHeaderField(name));
        } catch (NumberFormatException e) {
            return other;
        } catch (NullPointerException e) {
            return other;
        }
    }

    public long getHeaderFieldDate(String name, long other) {
        String s = getHeaderField(name);
        long t = s == null ? -1 : opti$date(s);
        return t < 0 ? other : t;
    }

    /** "Sun, 06 Nov 1994 08:49:37 GMT" and the older "Sunday, 06-Nov-94 08:49:37 GMT", or -1. */
    static long opti$date(String s) {
        String[] f = s.substring(s.indexOf(',') + 1).trim().replace('-', ' ').split(" +");
        if (f.length < 4) return -1;
        try {
            int d = Integer.parseInt(f[0]), y = Integer.parseInt(f[2]);
            int m = f[1].length() < 3 ? -1 : "janfebmaraprmayjunjulaugsepoctnovdec".indexOf(f[1].substring(0, 3).toLowerCase());
            String[] t = f[3].split(":");
            if (m < 0 || m % 3 != 0 || t.length != 3) return -1;
            if (y < 100) y += y < 70 ? 2000 : 1900;
            m = m / 3 + 1;
            // Days since 1970; the year starts in March, so the leap day is the last.
            long a = m > 2 ? y : y - 1, k = (m + 9) % 12;
            long days = a * 365 + a / 4 - a / 100 + a / 400 + (k * 153 + 2) / 5 + d - 719469;
            return (((days * 24 + Integer.parseInt(t[0])) * 60 + Integer.parseInt(t[1])) * 60 + Integer.parseInt(t[2])) * 1000;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public int getContentLength() {
        return getHeaderFieldInt("Content-Length", -1);
    }

    public long getContentLengthLong() {
        return getHeaderFieldLong("Content-Length", -1);
    }

    public String getContentType() {
        return getHeaderField("Content-Type");
    }

    public String getContentEncoding() {
        return getHeaderField("Content-Encoding");
    }

    public long getDate() {
        return getHeaderFieldDate("Date", 0);
    }

    public long getExpiration() {
        return getHeaderFieldDate("Expires", 0);
    }

    public long getLastModified() {
        return getHeaderFieldDate("Last-Modified", 0);
    }

    public Object getContent() throws IOException {
        return getInputStream();
    }

    public String toString() {
        return getClass().getName() + ":" + url;
    }
}

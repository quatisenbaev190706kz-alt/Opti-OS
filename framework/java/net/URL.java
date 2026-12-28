package java.net;

import java.io.IOException;
import java.io.InputStream;

public final class URL implements java.io.Serializable {
    private String protocol, host = "", file = "", ref;
    private int port = -1;
    private String userInfo;

    public URL(String spec) throws MalformedURLException {
        this(null, spec);
    }

    /** spec as a link on the page context */
    public URL(URL context, String spec) throws MalformedURLException {
        if (spec == null) throw new MalformedURLException("null");
        spec = spec.trim();
        String s = spec.startsWith("url:") ? spec.substring(4) : spec;
        int colon = s.indexOf(':');
        boolean absolute = colon > 0 && Character.isLetter(s.charAt(0));
        for (int i = 0; absolute && i < colon; i++) {
            char c = s.charAt(i);
            absolute = c < 128 && Character.isLetterOrDigit(c) || c == '+' || c == '-' || c == '.';
        }
        if (absolute) {
            protocol = s.substring(0, colon).toLowerCase();
            s = s.substring(colon + 1);
            // "http:page" is relative to the context.
            if (context != null && (!protocol.equals(context.protocol) || s.startsWith("/"))) context = null;
        } else if (context == null) {
            throw new MalformedURLException("no protocol: " + spec);
        } else {
            protocol = context.protocol;
        }
        int hash = s.indexOf('#');
        if (hash >= 0) {
            ref = s.substring(hash + 1);
            s = s.substring(0, hash);
        }
        if (s.startsWith("//")) {
            int end = 2;
            while (end < s.length() && s.charAt(end) != '/' && s.charAt(end) != '?') end++;
            authority(s.substring(2, end));
            file = s.substring(end);
        } else if (context != null) {
            host = context.host;
            port = context.port;
            userInfo = context.userInfo;
            if (s.isEmpty()) {
                file = context.file;
                if (hash < 0) ref = context.ref;
            } else if (s.startsWith("/")) {
                file = s;
            } else {
                String base = context.getPath();
                file = clean(s.startsWith("?") ? base + s : base.substring(0, base.lastIndexOf('/') + 1) + s);
                if (!file.startsWith("/") && !host.isEmpty()) file = clean("/" + s);
            }
        } else {
            file = s;
        }
        check();
    }

    public URL(String protocol, String host, String file) throws MalformedURLException {
        this(protocol, host, -1, file);
    }

    public URL(String protocol, String host, int port, String file) throws MalformedURLException {
        if (port < -1) throw new MalformedURLException("Invalid port number :" + port);
        this.protocol = protocol.toLowerCase();
        this.host = host;
        this.port = port;
        int hash = file.indexOf('#');
        this.file = hash < 0 ? file : file.substring(0, hash);
        if (hash >= 0) ref = file.substring(hash + 1);
        check();
    }

    private void check() throws MalformedURLException {
        if (!protocol.equals("http") && !protocol.equals("https") && !protocol.equals("file")) {
            throw new MalformedURLException("unknown protocol: " + protocol);
        }
    }

    private void authority(String a) throws MalformedURLException {
        int at = a.lastIndexOf('@');
        if (at >= 0) userInfo = a.substring(0, at);
        a = a.substring(at + 1);
        int colon = a.lastIndexOf(':');
        if (colon >= 0 && !a.endsWith("]")) {
            String p = a.substring(colon + 1);
            if (!p.isEmpty()) {
                try {
                    port = Integer.parseInt(p);
                } catch (NumberFormatException e) {
                    throw new MalformedURLException("For input string: \"" + p + "\"");
                }
                if (port < 0) throw new MalformedURLException("Invalid port number :" + port);
            }
            a = a.substring(0, colon);
        }
        host = a;
    }

    /** Resolves . and .. in the path. */
    private static String clean(String f) {
        int q = f.indexOf('?');
        String p = q < 0 ? f : f.substring(0, q);
        return p.contains("/.") || p.startsWith(".") ? URI.opti$dots(p) + (q < 0 ? "" : f.substring(q)) : f;
    }

    public String getProtocol() {
        return protocol;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public int getDefaultPort() {
        return protocol.equals("https") ? 443 : protocol.equals("http") ? 80 : -1;
    }

    public String getUserInfo() {
        return userInfo;
    }

    public String getAuthority() {
        if (host.isEmpty() && port < 0) return protocol.equals("file") ? null : "";
        return (userInfo == null ? "" : userInfo + "@") + host + (port < 0 ? "" : ":" + port);
    }

    public String getFile() {
        return file;
    }

    public String getPath() {
        int q = file.indexOf('?');
        return q < 0 ? file : file.substring(0, q);
    }

    public String getQuery() {
        int q = file.indexOf('?');
        return q < 0 ? null : file.substring(q + 1);
    }

    public String getRef() {
        return ref;
    }

    public String toExternalForm() {
        String a = getAuthority();
        return protocol + ":" + (a == null || a.isEmpty() ? "" : "//" + a) + file + (ref == null ? "" : "#" + ref);
    }

    public String toString() {
        return toExternalForm();
    }

    public URI toURI() throws URISyntaxException {
        return new URI(toString());
    }

    private int realPort() {
        return port < 0 ? getDefaultPort() : port;
    }

    public boolean sameFile(URL u) {
        return protocol.equals(u.protocol) && host.equalsIgnoreCase(u.host) && realPort() == u.realPort() && file.equals(u.file);
    }

    public boolean equals(Object o) {
        return o instanceof URL && sameFile((URL) o) && java.util.Objects.equals(ref, ((URL) o).ref);
    }

    public int hashCode() {
        return protocol.hashCode() + host.toLowerCase().hashCode() + file.hashCode() + realPort();
    }

    public URLConnection openConnection() throws IOException {
        if (protocol.equals("https")) return new opti.Https(this);
        if (protocol.equals("http")) return new opti.Http(this);
        throw new IOException("cannot open " + protocol + " URLs");
    }

    public final InputStream openStream() throws IOException {
        return openConnection().getInputStream();
    }
}

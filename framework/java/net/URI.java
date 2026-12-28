package java.net;

import java.nio.charset.StandardCharsets;

/** RFC 2396 as in the desktop Java; names and addresses are not checked closely. */
public final class URI implements Comparable<URI>, java.io.Serializable {
    private static final String MARKS = "-_.!~*'()", PATH = MARKS + ":@&=+$,;/", ALL = MARKS + ":@&=+$,;/?[]";

    private final String text;
    private String scheme, specific, authority, userInfo, host, path, query, fragment;
    private int port = -1;

    public URI(String s) throws URISyntaxException {
        text = s;
        parse(s);
    }

    public URI(String scheme, String specific, String fragment) throws URISyntaxException {
        this((scheme == null ? "" : scheme + ":") + quote(specific, ALL) + (fragment == null ? "" : "#" + quote(fragment, ALL)));
    }

    public URI(String scheme, String host, String path, String fragment) throws URISyntaxException {
        this(scheme, null, host, -1, path, null, fragment);
    }

    public URI(String scheme, String authority, String path, String query, String fragment) throws URISyntaxException {
        this(join(scheme, authority == null ? null : quote(authority, MARKS + ":@&=+$,;[]"), path, query, fragment));
    }

    public URI(String scheme, String userInfo, String host, int port, String path, String query, String fragment) throws URISyntaxException {
        this(join(scheme, host == null ? null : (userInfo == null ? "" : quote(userInfo, MARKS + ":&=+$,;") + "@") + host
            + (port < 0 ? "" : ":" + port), path, query, fragment));
    }

    private static String join(String scheme, String authority, String path, String query, String fragment) {
        return (scheme == null ? "" : scheme + ":") + (authority == null ? "" : "//" + authority)
            + (path == null ? "" : quote(path, PATH)) + (query == null ? "" : "?" + quote(query, ALL))
            + (fragment == null ? "" : "#" + quote(fragment, ALL));
    }

    public static URI create(String s) {
        try {
            return new URI(s);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }

    private static boolean plain(char c) {
        return c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9';
    }

    /** Letters of other alphabets are left as they are. */
    private static String quote(String s, String allowed) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (plain(c) || allowed.indexOf(c) >= 0 || c > 0x9f && c != 0xa0) b.append(c);
            else hex(b, c);
        }
        return b.toString();
    }

    private static void hex(StringBuilder b, int c) {
        b.append('%').append("0123456789ABCDEF".charAt(c >> 4 & 15)).append("0123456789ABCDEF".charAt(c & 15));
    }

    private void check(String part, int at, String allowed, String name) throws URISyntaxException {
        for (int i = 0; i < part.length(); i++) {
            char c = part.charAt(i);
            if (c == '%') {
                if (i + 2 >= part.length() || Character.digit(part.charAt(i + 1), 16) < 0 || Character.digit(part.charAt(i + 2), 16) < 0) {
                    throw new URISyntaxException(text, "Malformed escape pair", at + i);
                }
            } else if (!plain(c) && allowed.indexOf(c) < 0 && !(c > 0x9f && c != 0xa0)) {
                throw new URISyntaxException(text, "Illegal character in " + name, at + i);
            }
        }
    }

    private void parse(String s) throws URISyntaxException {
        if (s.isEmpty()) {
            path = specific = "";
            return;
        }
        int hash = s.indexOf('#'), end = hash < 0 ? s.length() : hash, from = 0;
        if (hash >= 0) {
            fragment = s.substring(hash + 1);
            check(fragment, hash + 1, ALL, "fragment");
        }
        int colon = s.indexOf(':'), stop = 0;
        while (stop < end && "/?#".indexOf(s.charAt(stop)) < 0) stop++;
        if (colon == 0) throw new URISyntaxException(s, "Expected scheme name", 0);
        if (colon > 0 && colon < stop) {
            scheme = s.substring(0, colon);
            for (int i = 0; i < colon; i++) {
                if (!plain(s.charAt(i)) && (i == 0 || "+-.".indexOf(s.charAt(i)) < 0) || i == 0 && !Character.isLetter(s.charAt(0))) {
                    throw new URISyntaxException(s, "Illegal character in scheme name", i);
                }
            }
            from = colon + 1;
        }
        specific = s.substring(from, end);
        if (scheme != null && specific.isEmpty()) throw new URISyntaxException(s, "Expected scheme-specific part", from);
        if (scheme != null && !specific.startsWith("/")) {
            check(specific, from, ALL, "opaque part");
            return;
        }
        int q = specific.indexOf('?');
        if (q >= 0) {
            query = specific.substring(q + 1);
            check(query, from + q + 1, ALL, "query");
        }
        String rest = q < 0 ? specific : specific.substring(0, q);
        if (rest.startsWith("//")) {
            int slash = rest.indexOf('/', 2);
            authority = rest.substring(2, slash < 0 ? rest.length() : slash);
            rest = slash < 0 ? "" : rest.substring(slash);
            if (authority.isEmpty()) {
                authority = null;
                if (rest.isEmpty()) throw new URISyntaxException(s, "Expected authority", from + 2);
            } else {
                check(authority, from + 2, MARKS + ":@&=+$,;[]", "authority");
                server();
            }
            from = end - (q < 0 ? 0 : query.length() + 1) - rest.length();
        }
        path = rest;
        check(path, from, PATH, "path");
    }

    private void server() {
        int at = authority.lastIndexOf('@');
        String h = authority.substring(at + 1);
        int colon = h.lastIndexOf(':'), p = -1;
        if (colon >= 0 && !h.endsWith("]")) {
            String d = h.substring(colon + 1);
            for (int i = 0; i < d.length(); i++) if (!Character.isDigit(d.charAt(i))) return;
            if (d.length() > 9) return;
            if (!d.isEmpty()) p = Integer.parseInt(d);
            h = h.substring(0, colon);
        }
        // An underscore or another alphabet: an authority, but not a host.
        for (int i = 0; i < h.length(); i++) if (!plain(h.charAt(i)) && "-.[]:".indexOf(h.charAt(i)) < 0) return;
        if (h.isEmpty()) return;
        host = h;
        port = p;
        if (at >= 0) userInfo = authority.substring(0, at);
    }

    static String opti$dots(String p) {
        java.util.ArrayList<String> out = new java.util.ArrayList<String>();
        boolean root = p.startsWith("/");
        String[] parts = (root ? p.substring(1) : p).split("/", -1);
        for (int i = 0; i < parts.length; i++) {
            boolean last = i == parts.length - 1, up = parts[i].equals("..");
            if (!up && !parts[i].equals(".")) {
                out.add(parts[i]);
                continue;
            }
            if (up) {
                if (!out.isEmpty() && !out.get(out.size() - 1).equals("..")) out.remove(out.size() - 1);
                else {
                    out.add("..");
                    if (last) out.add("");
                    continue;
                }
            }
            // A path that ended in a directory still does.
            if (last) out.add("");
        }
        return (root ? "/" : "") + String.join("/", out);
    }

    private static String decode(String s) {
        return s == null || s.indexOf('%') < 0 ? s : opti$unescape(s, false);
    }

    /** Percent signs back to characters; plus is a space in forms. */
    static String opti$unescape(String s, boolean form) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); ) {
            if (s.charAt(i) != '%') {
                char c = s.charAt(i++);
                b.append(form && c == '+' ? ' ' : c);
                continue;
            }
            byte[] v = new byte[s.length() / 3 + 1];
            int n = 0;
            while (i < s.length() && s.charAt(i) == '%') {
                int h = i + 2 < s.length() ? Character.digit(s.charAt(i + 1), 16) : -1;
                int l = h >= 0 ? Character.digit(s.charAt(i + 2), 16) : -1;
                if (l < 0) throw new IllegalArgumentException("Invalid % sequence at " + i + ": " + s);
                v[n++] = (byte) (h << 4 | l);
                i += 3;
            }
            b.append(new String(v, 0, n, StandardCharsets.UTF_8));
        }
        return b.toString();
    }

    public String getScheme() {
        return scheme;
    }

    public boolean isAbsolute() {
        return scheme != null;
    }

    public boolean isOpaque() {
        return path == null;
    }

    public String getRawSchemeSpecificPart() {
        return specific;
    }

    public String getSchemeSpecificPart() {
        return decode(specific);
    }

    public String getRawAuthority() {
        return authority;
    }

    public String getAuthority() {
        return decode(authority);
    }

    public String getRawUserInfo() {
        return userInfo;
    }

    public String getUserInfo() {
        return decode(userInfo);
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public String getRawPath() {
        return path;
    }

    public String getPath() {
        return decode(path);
    }

    public String getRawQuery() {
        return query;
    }

    public String getQuery() {
        return decode(query);
    }

    public String getRawFragment() {
        return fragment;
    }

    public String getFragment() {
        return decode(fragment);
    }

    private URI with(String s, String a, String p, String q, String f) {
        return create((s == null ? "" : s + ":") + (a == null ? "" : "//" + a) + p + (q == null ? "" : "?" + q) + (f == null ? "" : "#" + f));
    }

    public URI normalize() {
        if (isOpaque()) return this;
        String p = opti$dots(path);
        return p.equals(path) ? this : with(scheme, authority, p, query, fragment);
    }

    public URI resolve(URI u) {
        if (u.isOpaque() || isOpaque() || u.scheme != null) return u;
        if (u.authority != null) return with(scheme, u.authority, u.path, u.query, u.fragment);
        if (u.path.isEmpty() && u.query == null && u.fragment != null) return with(scheme, authority, path, query, u.fragment);
        String p = u.path.startsWith("/") ? u.path : path.substring(0, path.lastIndexOf('/') + 1) + u.path;
        return with(scheme, authority, p.contains(".") ? opti$dots(p) : p, u.query, u.fragment);
    }

    public URI resolve(String s) {
        return resolve(create(s));
    }

    public URL toURL() throws MalformedURLException {
        if (!isAbsolute()) throw new IllegalArgumentException("URI is not absolute");
        return new URL(toString());
    }

    public String toASCIIString() {
        StringBuilder b = new StringBuilder();
        for (byte c : text.getBytes(StandardCharsets.UTF_8)) {
            if (c < 0) hex(b, c);
            else b.append((char) c);
        }
        return b.toString();
    }

    public String toString() {
        return text;
    }

    public boolean equals(Object o) {
        return o instanceof URI && text.equals(((URI) o).text);
    }

    public int hashCode() {
        return text.hashCode();
    }

    public int compareTo(URI u) {
        return text.compareTo(u.text);
    }
}

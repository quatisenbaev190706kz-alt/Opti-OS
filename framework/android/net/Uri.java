package android.net;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Takes any text; parts that are not there are null. */
public class Uri implements android.os.Parcelable, Comparable<Uri> {
    private static final String KEEP = "_-!.~'()*";
    public static final Uri EMPTY = new Uri("");

    private final String text;
    private String scheme, specific, authority, path, query, fragment;

    private Uri(String s) {
        text = s;
        int hash = s.indexOf('#');
        if (hash >= 0) {
            fragment = s.substring(hash + 1);
            s = s.substring(0, hash);
        }
        int colon = s.indexOf(':'), slash = s.indexOf('/');
        if (colon > 0 && (slash < 0 || colon < slash)) {
            scheme = s.substring(0, colon);
            s = s.substring(colon + 1);
        }
        specific = s;
        if (scheme != null && !s.startsWith("/")) return;
        if (s.startsWith("//")) {
            int end = 2;
            while (end < s.length() && "/?".indexOf(s.charAt(end)) < 0) end++;
            authority = s.substring(2, end);
            s = s.substring(end);
        }
        int q = s.indexOf('?');
        if (q >= 0) query = s.substring(q + 1);
        path = q < 0 ? s : s.substring(0, q);
    }

    public static Uri parse(String s) {
        if (s == null) throw new NullPointerException("uriString");
        return new Uri(s);
    }

    public static Uri fromParts(String scheme, String specific, String fragment) {
        return new Uri(scheme + ":" + encode(specific) + (fragment == null ? "" : "#" + encode(fragment)));
    }

    public static String encode(String s) {
        return encode(s, null);
    }

    public static String encode(String s, String allow) {
        return s == null ? null : URLEncoder.opti$escape(s, StandardCharsets.UTF_8, allow == null ? KEEP : KEEP + allow, false);
    }

    public static String decode(String s) {
        if (s == null) return null;
        try {
            return java.net.URLDecoder.decode(s.replace("+", "%2B"));
        } catch (IllegalArgumentException e) {
            return s;
        }
    }

    public String getScheme() {
        return scheme;
    }

    public boolean isAbsolute() {
        return scheme != null;
    }

    public boolean isRelative() {
        return scheme == null;
    }

    public boolean isOpaque() {
        return path == null;
    }

    public boolean isHierarchical() {
        return path != null;
    }

    public String getEncodedSchemeSpecificPart() {
        return specific;
    }

    public String getSchemeSpecificPart() {
        return decode(specific);
    }

    public String getEncodedAuthority() {
        return authority;
    }

    public String getAuthority() {
        return decode(authority);
    }

    public String getUserInfo() {
        int at = authority == null ? -1 : authority.lastIndexOf('@');
        return at < 0 ? null : decode(authority.substring(0, at));
    }

    public String getHost() {
        if (authority == null) return null;
        String h = authority.substring(authority.lastIndexOf('@') + 1);
        int colon = h.lastIndexOf(':');
        return decode(colon < 0 || h.endsWith("]") ? h : h.substring(0, colon));
    }

    public int getPort() {
        int colon = authority == null ? -1 : authority.lastIndexOf(':');
        try {
            return colon < 0 || colon < authority.lastIndexOf('@') ? -1 : Integer.parseInt(authority.substring(colon + 1));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public String getEncodedPath() {
        return path;
    }

    public String getPath() {
        return decode(path);
    }

    public List<String> getPathSegments() {
        ArrayList<String> l = new ArrayList<String>();
        if (path != null) for (String s : path.split("/")) if (!s.isEmpty()) l.add(decode(s));
        return Collections.unmodifiableList(l);
    }

    public String getLastPathSegment() {
        List<String> l = getPathSegments();
        return l.isEmpty() ? null : l.get(l.size() - 1);
    }

    public String getEncodedQuery() {
        return query;
    }

    public String getQuery() {
        return decode(query);
    }

    public String getEncodedFragment() {
        return fragment;
    }

    public String getFragment() {
        return decode(fragment);
    }

    /** Names and values in turn, decoded. */
    private ArrayList<String> parameters() {
        if (isOpaque()) throw new UnsupportedOperationException("This isn't a hierarchical URI.");
        ArrayList<String> l = new ArrayList<String>();
        if (query == null) return l;
        for (String p : query.split("&")) {
            if (p.isEmpty()) continue;
            int eq = p.indexOf('=');
            l.add(decode(eq < 0 ? p : p.substring(0, eq)));
            l.add(eq < 0 ? "" : decode(p.substring(eq + 1).replace('+', ' ')));
        }
        return l;
    }

    public String getQueryParameter(String name) {
        List<String> l = getQueryParameters(name);
        return l.isEmpty() ? null : l.get(0);
    }

    public List<String> getQueryParameters(String name) {
        ArrayList<String> all = parameters(), l = new ArrayList<String>();
        for (int i = 0; i < all.size(); i += 2) if (all.get(i).equals(name)) l.add(all.get(i + 1));
        return Collections.unmodifiableList(l);
    }

    public Set<String> getQueryParameterNames() {
        ArrayList<String> all = parameters();
        LinkedHashSet<String> s = new LinkedHashSet<String>();
        for (int i = 0; i < all.size(); i += 2) s.add(all.get(i));
        return Collections.unmodifiableSet(s);
    }

    public boolean getBooleanQueryParameter(String name, boolean other) {
        String v = getQueryParameter(name);
        return v == null ? other : !v.equalsIgnoreCase("false") && !v.equals("0");
    }

    public static Uri withAppendedPath(Uri base, String part) {
        return base.buildUpon().appendEncodedPath(part).build();
    }

    public Builder buildUpon() {
        Builder b = new Builder();
        b.scheme = scheme;
        b.opaque = isOpaque() ? specific : null;
        b.authority = authority;
        b.path = path;
        b.query = query;
        b.fragment = fragment;
        return b;
    }

    public String toString() {
        return text;
    }

    public boolean equals(Object o) {
        return o instanceof Uri && text.equals(((Uri) o).text);
    }

    public int hashCode() {
        return text.hashCode();
    }

    public int compareTo(Uri u) {
        return text.compareTo(u.text);
    }

    public static final class Builder {
        private String scheme, opaque, authority, path, query, fragment;

        public Builder scheme(String s) {
            scheme = s;
            return this;
        }

        public Builder opaquePart(String s) {
            opaque = Uri.encode(s);
            return this;
        }

        public Builder authority(String s) {
            opaque = null;
            authority = Uri.encode(s, "@:[]");
            return this;
        }

        public Builder encodedAuthority(String s) {
            opaque = null;
            authority = s;
            return this;
        }

        public Builder path(String s) {
            return encodedPath(Uri.encode(s, "/"));
        }

        public Builder encodedPath(String s) {
            opaque = null;
            path = s;
            return this;
        }

        public Builder appendPath(String s) {
            return appendEncodedPath(Uri.encode(s));
        }

        public Builder appendEncodedPath(String s) {
            String p = path == null ? "" : path;
            while (s.startsWith("/")) s = s.substring(1);
            return encodedPath(p + (p.endsWith("/") ? "" : "/") + s);
        }

        public Builder query(String s) {
            return encodedQuery(Uri.encode(s, "=&"));
        }

        public Builder encodedQuery(String s) {
            opaque = null;
            query = s;
            return this;
        }

        public Builder appendQueryParameter(String name, String value) {
            String p = Uri.encode(name) + "=" + Uri.encode(value);
            return encodedQuery(query == null || query.isEmpty() ? p : query + "&" + p);
        }

        public Builder clearQuery() {
            query = null;
            return this;
        }

        public Builder fragment(String s) {
            return encodedFragment(Uri.encode(s));
        }

        public Builder encodedFragment(String s) {
            fragment = s;
            return this;
        }

        public Uri build() {
            return new Uri(toString());
        }

        public String toString() {
            StringBuilder b = new StringBuilder();
            if (scheme != null) b.append(scheme).append(':');
            if (opaque != null) {
                b.append(opaque);
            } else {
                if (authority != null) b.append("//").append(authority);
                if (path != null) b.append(authority != null && !path.isEmpty() && !path.startsWith("/") ? "/" : "").append(path);
                if (query != null) b.append('?').append(query);
            }
            if (fragment != null) b.append('#').append(fragment);
            return b.toString();
        }
    }
}

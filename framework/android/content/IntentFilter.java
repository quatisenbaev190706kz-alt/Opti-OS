package android.content;

import android.net.Uri;
import android.os.PatternMatcher;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Set;

public class IntentFilter implements android.os.Parcelable {
    public static final int SYSTEM_HIGH_PRIORITY = 1000, SYSTEM_LOW_PRIORITY = -1000;
    public static final int MATCH_CATEGORY_EMPTY = 0x100000, MATCH_CATEGORY_SCHEME = 0x200000, MATCH_CATEGORY_HOST = 0x300000, MATCH_CATEGORY_PATH = 0x500000, MATCH_CATEGORY_TYPE = 0x600000;
    public static final int MATCH_ADJUSTMENT_NORMAL = 0x8000, NO_MATCH_TYPE = -1, NO_MATCH_DATA = -2, NO_MATCH_ACTION = -3, NO_MATCH_CATEGORY = -4;

    public static class MalformedMimeTypeException extends android.util.AndroidException {
        public MalformedMimeTypeException() {}

        public MalformedMimeTypeException(String s) {
            super(s);
        }
    }

    public static final class AuthorityEntry {
        private final String host;
        private final int port;

        public AuthorityEntry(String host, String port) {
            this.host = host;
            this.port = port == null ? -1 : Integer.parseInt(port);
        }

        public String getHost() {
            return host;
        }

        public int getPort() {
            return port;
        }

        public int match(Uri u) {
            String h = u.getHost();
            if (h == null) return NO_MATCH_DATA;
            boolean same = host.startsWith("*") ? h.toLowerCase().endsWith(host.substring(1).toLowerCase()) : h.equalsIgnoreCase(host);
            return same && (port < 0 || port == u.getPort()) ? MATCH_CATEGORY_HOST : NO_MATCH_DATA;
        }
    }

    private final ArrayList<String> actions = new ArrayList<String>(), categories = new ArrayList<String>(), schemes = new ArrayList<String>(), types = new ArrayList<String>();
    private final ArrayList<AuthorityEntry> hosts = new ArrayList<AuthorityEntry>();
    private final ArrayList<PatternMatcher> paths = new ArrayList<PatternMatcher>();
    private int priority;

    public IntentFilter() {}

    public IntentFilter(String action) {
        addAction(action);
    }

    public IntentFilter(String action, String type) throws MalformedMimeTypeException {
        addAction(action);
        addDataType(type);
    }

    public IntentFilter(IntentFilter o) {
        actions.addAll(o.actions);
        categories.addAll(o.categories);
        schemes.addAll(o.schemes);
        types.addAll(o.types);
        hosts.addAll(o.hosts);
        paths.addAll(o.paths);
        priority = o.priority;
    }

    public static IntentFilter create(String action, String type) {
        try {
            return new IntentFilter(action, type);
        } catch (MalformedMimeTypeException e) {
            throw new RuntimeException("Bad MIME type", e);
        }
    }

    public final void setPriority(int p) {
        priority = p;
    }

    public final int getPriority() {
        return priority;
    }

    public final void addAction(String a) {
        if (!actions.contains(a)) actions.add(a);
    }

    public final int countActions() {
        return actions.size();
    }

    public final String getAction(int i) {
        return actions.get(i);
    }

    public final boolean hasAction(String a) {
        return a != null && actions.contains(a);
    }

    public final boolean matchAction(String a) {
        return hasAction(a);
    }

    public final Iterator<String> actionsIterator() {
        return actions.iterator();
    }

    public final void addCategory(String c) {
        if (!categories.contains(c)) categories.add(c);
    }

    public final int countCategories() {
        return categories.size();
    }

    public final String getCategory(int i) {
        return categories.get(i);
    }

    public final boolean hasCategory(String c) {
        return categories.contains(c);
    }

    public final String matchCategories(Set<String> want) {
        if (want != null) for (String c : want) if (!categories.contains(c)) return c;
        return null;
    }

    public final void addDataType(String t) throws MalformedMimeTypeException {
        if (t.indexOf('/') <= 0) throw new MalformedMimeTypeException(t);
        if (!types.contains(t)) types.add(t);
    }

    public final int countDataTypes() {
        return types.size();
    }

    public final String getDataType(int i) {
        return types.get(i);
    }

    public final boolean hasDataType(String t) {
        if (t == null) return false;
        String base = t.substring(0, t.indexOf('/') + 1);
        for (String m : types) if (m.equals(t) || m.equals("*/*") || m.equals(base + "*") || t.equals("*/*") || t.endsWith("/*") && m.startsWith(base)) return true;
        return false;
    }

    public final void addDataScheme(String s) {
        if (!schemes.contains(s)) schemes.add(s);
    }

    public final int countDataSchemes() {
        return schemes.size();
    }

    public final String getDataScheme(int i) {
        return schemes.get(i);
    }

    public final boolean hasDataScheme(String s) {
        return schemes.contains(s);
    }

    public final void addDataAuthority(String host, String port) {
        hosts.add(new AuthorityEntry(host, port));
    }

    public final int countDataAuthorities() {
        return hosts.size();
    }

    public final AuthorityEntry getDataAuthority(int i) {
        return hosts.get(i);
    }

    public final void addDataPath(String p, int how) {
        paths.add(new PatternMatcher(p, how));
    }

    public final int countDataPaths() {
        return paths.size();
    }

    public final boolean hasDataPath(String p) {
        for (PatternMatcher m : paths) if (m.match(p)) return true;
        return false;
    }

    public final int matchData(String type, String scheme, Uri u) {
        if (types.isEmpty() && schemes.isEmpty()) return type == null && u == null ? MATCH_CATEGORY_EMPTY + MATCH_ADJUSTMENT_NORMAL : NO_MATCH_DATA;
        int r = MATCH_CATEGORY_EMPTY;
        if (!schemes.isEmpty()) {
            if (!schemes.contains(scheme == null ? "" : scheme)) return NO_MATCH_DATA;
            r = MATCH_CATEGORY_SCHEME;
            if (!hosts.isEmpty() && u != null) {
                int m = NO_MATCH_DATA;
                for (AuthorityEntry h : hosts) m = Math.max(m, h.match(u));
                if (m < 0) return NO_MATCH_DATA;
                if (!paths.isEmpty() && !hasDataPath(u.getPath())) return NO_MATCH_DATA;
                r = paths.isEmpty() ? m : MATCH_CATEGORY_PATH;
            }
        } else if (scheme != null && !scheme.isEmpty() && !scheme.equals("content") && !scheme.equals("file")) {
            return NO_MATCH_DATA;
        }
        if (!types.isEmpty()) return hasDataType(type) ? MATCH_CATEGORY_TYPE + MATCH_ADJUSTMENT_NORMAL : NO_MATCH_TYPE;
        return type != null ? NO_MATCH_TYPE : r + MATCH_ADJUSTMENT_NORMAL;
    }

    public final int match(ContentResolver r, Intent i, boolean resolve, String tag) {
        return match(i.getAction(), resolve ? i.resolveType(r) : i.getType(), i.getScheme(), i.getData(), i.getCategories(), tag);
    }

    public final int match(String action, String type, String scheme, Uri data, Set<String> categories, String tag) {
        if (action != null && !hasAction(action)) return NO_MATCH_ACTION;
        int m = matchData(type, scheme, data);
        return m < 0 ? m : matchCategories(categories) != null ? NO_MATCH_CATEGORY : m;
    }
}

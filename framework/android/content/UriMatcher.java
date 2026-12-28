package android.content;

import android.net.Uri;
import java.util.ArrayList;
import java.util.List;

public class UriMatcher {
    public static final int NO_MATCH = -1;

    private static final class Rule {
        String authority;
        String[] parts;
        int code;
    }

    private final ArrayList<Rule> rules = new ArrayList<Rule>();
    private final int root;

    public UriMatcher(int code) {
        root = code;
    }

    public void addURI(String authority, String path, int code) {
        if (code < 0) throw new IllegalArgumentException("code " + code + " is invalid: it must be positive");
        Rule r = new Rule();
        r.authority = authority;
        if (path != null && path.startsWith("/")) path = path.substring(1);
        r.parts = path == null || path.isEmpty() ? new String[0] : path.split("/");
        r.code = code;
        rules.add(r);
    }

    public int match(Uri u) {
        List<String> l = u.getPathSegments();
        if (l.isEmpty() && u.getAuthority() == null) return root;
        Rule best = null;
        for (Rule r : rules) {
            if (!r.authority.equals(u.getAuthority()) || r.parts.length != l.size()) continue;
            boolean ok = true;
            for (int i = 0; ok && i < r.parts.length; i++) ok = fits(r.parts[i], l.get(i));
            // A name beats a pattern, whichever came first.
            if (ok && (best == null || patterns(r) < patterns(best))) best = r;
        }
        return best == null ? NO_MATCH : best.code;
    }

    private static int patterns(Rule r) {
        int n = 0;
        for (String s : r.parts) n = n * 3 + (s.equals("*") ? 2 : s.equals("#") ? 1 : 0);
        return n;
    }

    private static boolean fits(String p, String s) {
        if (p.equals("*")) return true;
        if (!p.equals("#")) return p.equals(s);
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) < '0' || s.charAt(i) > '9') return false;
        return true;
    }
}

package android.os;

public class PatternMatcher implements Parcelable {
    public static final int PATTERN_LITERAL = 0, PATTERN_PREFIX = 1, PATTERN_SIMPLE_GLOB = 2;

    private final String pattern;
    private final int type;

    public PatternMatcher(String p, int type) {
        pattern = p;
        this.type = type;
    }

    public final String getPath() {
        return pattern;
    }

    public final int getType() {
        return type;
    }

    public boolean match(String s) {
        if (s == null) return false;
        return type == PATTERN_LITERAL ? s.equals(pattern) : type == PATTERN_PREFIX ? s.startsWith(pattern) : glob(0, s, 0);
    }

    /** "." is any character, "*" any number of the one before it, "\" takes the next one as it is. */
    private boolean glob(int p, String s, int i) {
        if (p == pattern.length()) return i == s.length();
        char c = pattern.charAt(p);
        boolean any = c == '.';
        if (c == '\\' && p + 1 < pattern.length()) c = pattern.charAt(++p);
        if (p + 1 < pattern.length() && pattern.charAt(p + 1) == '*') {
            while (true) {
                if (glob(p + 2, s, i)) return true;
                if (i == s.length() || !any && s.charAt(i) != c) return false;
                i++;
            }
        }
        return i < s.length() && (any || s.charAt(i) == c) && glob(p + 1, s, i + 1);
    }

    public String toString() {
        return "PatternMatcher{" + pattern + "}";
    }
}

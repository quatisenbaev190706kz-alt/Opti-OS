package android.text;

import java.util.ArrayList;
import java.util.Iterator;

public class TextUtils {
    private TextUtils() {}

    public enum TruncateAt { START, MIDDLE, END, MARQUEE }

    public interface StringSplitter extends Iterable<String> {
        void setString(String s);
    }

    public static class SimpleStringSplitter implements StringSplitter, Iterator<String> {
        private final char by;
        private String s = "";
        private int at;

        public SimpleStringSplitter(char c) {
            by = c;
        }

        public void setString(String s) {
            this.s = s;
            at = 0;
        }

        public Iterator<String> iterator() {
            return this;
        }

        public boolean hasNext() {
            return at < s.length();
        }

        public String next() {
            int e = s.indexOf(by, at);
            if (e < 0) e = s.length();
            String r = s.substring(at, e);
            at = e + 1;
            return r;
        }

        public void remove() {
            throw new UnsupportedOperationException();
        }
    }

    public static boolean isEmpty(CharSequence s) {
        return s == null || s.length() == 0;
    }

    public static boolean equals(CharSequence a, CharSequence b) {
        return a == b || a != null && b != null && a.toString().equals(b.toString());
    }

    public static boolean isDigitsOnly(CharSequence s) {
        for (int i = 0; i < s.length(); i++) if (!Character.isDigit(s.charAt(i))) return false;
        return true;
    }

    public static boolean isGraphic(CharSequence s) {
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) > ' ') return true;
        return false;
    }

    public static int getTrimmedLength(CharSequence s) {
        return s.toString().trim().length();
    }

    public static String nullIfEmpty(String s) {
        return isEmpty(s) ? null : s;
    }

    public static String join(CharSequence sep, Iterable parts) {
        StringBuilder b = new StringBuilder();
        boolean first = true;
        for (Object o : parts) {
            if (!first) b.append(sep);
            first = false;
            b.append(o);
        }
        return b.toString();
    }

    public static String join(CharSequence sep, Object[] parts) {
        return join(sep, java.util.Arrays.asList(parts));
    }

    public static String[] split(String s, String regex) {
        return s.isEmpty() ? new String[0] : s.split(regex, -1);
    }

    public static CharSequence concat(CharSequence... parts) {
        SpannableStringBuilder b = new SpannableStringBuilder();
        boolean spans = false;
        for (CharSequence p : parts) {
            if (p == null) continue;
            spans |= p instanceof Spanned;
            b.append(p);
        }
        return spans ? new SpannedString(b) : b.toString();
    }

    public static CharSequence replace(CharSequence s, String[] from, CharSequence[] to) {
        SpannableStringBuilder b = new SpannableStringBuilder(s);
        for (int i = 0; i < from.length; i++) {
            int at = b.toString().indexOf(from[i]);
            if (at >= 0) b.replace(at, at + from[i].length(), to[i]);
        }
        return b;
    }

    public static CharSequence expandTemplate(CharSequence s, CharSequence... v) {
        SpannableStringBuilder b = new SpannableStringBuilder(s);
        for (int i = 0; i + 1 < b.length(); i++) {
            if (b.charAt(i) != '^') continue;
            int d = b.charAt(i + 1) - '1';
            if (b.charAt(i + 1) == '^') {
                b.delete(i + 1, i + 2);
            } else if (d >= 0 && d < v.length) {
                b.replace(i, i + 2, v[d]);
                i += v[d].length() - 1;
            }
        }
        return b;
    }

    public static CharSequence stringOrSpannedString(CharSequence s) {
        return s == null ? null : s instanceof Spanned ? new SpannedString(s) : s.toString();
    }

    public static String substring(CharSequence s, int from, int to) {
        return s.toString().substring(from, to);
    }

    public static int indexOf(CharSequence s, char c) {
        return s.toString().indexOf(c);
    }

    public static int indexOf(CharSequence s, char c, int from) {
        return s.toString().indexOf(c, from);
    }

    public static int indexOf(CharSequence s, CharSequence t) {
        return s.toString().indexOf(t.toString());
    }

    public static int lastIndexOf(CharSequence s, char c) {
        return s.toString().lastIndexOf(c);
    }

    public static boolean regionMatches(CharSequence a, int ai, CharSequence b, int bi, int n) {
        return a.toString().regionMatches(ai, b.toString(), bi, n);
    }

    public static void getChars(CharSequence s, int from, int to, char[] out, int at) {
        for (int i = from; i < to; i++) out[at++] = s.charAt(i);
    }

    public static CharSequence ellipsize(CharSequence s, TextPaint p, float room, TruncateAt where) {
        if (p.measureText(s, 0, s.length()) <= room) return s;
        int n = s.length();
        while (n > 0 && p.measureText(s, 0, n) + p.measureText("…") > room) n--;
        String t = s.toString();
        if (where == TruncateAt.START) return "…" + t.substring(t.length() - n);
        if (where == TruncateAt.MIDDLE) return t.substring(0, n / 2) + "…" + t.substring(t.length() - (n - n / 2));
        return t.substring(0, n) + "…";
    }

    public static String htmlEncode(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("'", "&#39;").replace("\"", "&quot;");
    }

    public static void copySpansFrom(Spanned s, int from, int to, Class kind, Spannable into, int at) {
        for (Object o : s.getSpans(from, to, kind == null ? Object.class : (Class<?>) kind)) {
            into.setSpan(o, Math.max(from, s.getSpanStart(o)) - from + at, Math.min(to, s.getSpanEnd(o)) - from + at, s.getSpanFlags(o));
        }
    }

    public static int getLayoutDirectionFromLocale(java.util.Locale l) {
        return 0;
    }

    public static int getCapsMode(CharSequence s, int at, int modes) {
        return 0;
    }

    public static void writeToParcel(CharSequence s, android.os.Parcel p, int flags) {
        p.writeString(s == null ? null : s.toString());
    }

    public static final android.os.Parcelable.Creator<CharSequence> CHAR_SEQUENCE_CREATOR = new android.os.Parcelable.Creator<CharSequence>() {
        public CharSequence createFromParcel(android.os.Parcel p) {
            return p.readString();
        }

        public CharSequence[] newArray(int n) {
            return new CharSequence[n];
        }
    };
}

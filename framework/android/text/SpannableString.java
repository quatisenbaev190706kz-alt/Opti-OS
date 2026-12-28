package android.text;

import opti.Spans;

public class SpannableString implements Spannable, GetChars {
    private final String text;
    private final Spans spans = new Spans();

    public SpannableString(CharSequence s) {
        text = s.toString();
        spans.copy(s, 0, text.length(), 0);
    }

    public static SpannableString valueOf(CharSequence s) {
        return s instanceof SpannableString ? (SpannableString) s : new SpannableString(s);
    }

    public void setSpan(Object o, int from, int to, int flags) {
        spans.set(o, from, to, flags, text.length());
    }

    public void removeSpan(Object o) {
        spans.remove(o);
    }

    public <T> T[] getSpans(int from, int to, Class<T> type) {
        return spans.get(from, to, type);
    }

    public int getSpanStart(Object o) {
        return spans.start(o);
    }

    public int getSpanEnd(Object o) {
        return spans.end(o);
    }

    public int getSpanFlags(Object o) {
        return spans.flags(o);
    }

    public int nextSpanTransition(int from, int limit, Class type) {
        return spans.next(from, limit, type);
    }

    public int length() {
        return text.length();
    }

    public char charAt(int i) {
        return text.charAt(i);
    }

    public CharSequence subSequence(int from, int to) {
        SpannableString s = new SpannableString(text.substring(from, to));
        s.spans.copy(this, from, to, 0);
        return s;
    }

    public void getChars(int from, int to, char[] out, int at) {
        text.getChars(from, to, out, at);
    }

    public String toString() {
        return text;
    }

    public boolean equals(Object o) {
        return o instanceof SpannableString && text.equals(o.toString());
    }

    public int hashCode() {
        return text.hashCode();
    }
}

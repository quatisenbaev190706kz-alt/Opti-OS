package android.text;

import opti.Spans;

public class SpannableStringBuilder implements Editable {
    private static final InputFilter[] NONE = {};

    private final StringBuilder b = new StringBuilder();
    private final Spans spans = new Spans();
    private InputFilter[] filters = NONE;

    public SpannableStringBuilder() {}

    public SpannableStringBuilder(CharSequence s) {
        b.append(s);
        spans.copy(s, 0, s.length(), 0);
    }

    public SpannableStringBuilder(CharSequence s, int from, int to) {
        this(s.subSequence(from, to));
    }

    public static SpannableStringBuilder valueOf(CharSequence s) {
        return s instanceof SpannableStringBuilder ? (SpannableStringBuilder) s : new SpannableStringBuilder(s);
    }

    public SpannableStringBuilder replace(int from, int to, CharSequence s) {
        for (InputFilter f : filters) {
            CharSequence r = f.filter(s, 0, s.length(), this, from, to);
            if (r != null) s = r;
        }
        int gone = to - from, come = s.length();
        if (gone == 0 && come == 0) return this;
        opti$edit(0, from, gone, come);
        b.replace(from, to, s.toString());
        spans.replaced(from, to, come);
        spans.copy(s, 0, come, from);
        opti$edit(1, from, gone, come);
        opti$edit(2, from, gone, come);
        return this;
    }

    /** Before a change, after it, and when everybody has heard of it. */
    protected void opti$edit(int step, int at, int gone, int come) {
        if (spans.isEmpty()) return;
        for (TextWatcher w : getSpans(0, length(), TextWatcher.class)) {
            if (step == 0) w.beforeTextChanged(this, at, gone, come);
            else if (step == 1) w.onTextChanged(this, at, gone, come);
            else w.afterTextChanged(this);
        }
    }

    public SpannableStringBuilder replace(int from, int to, CharSequence s, int start, int end) {
        return replace(from, to, s.subSequence(start, end));
    }

    public SpannableStringBuilder insert(int at, CharSequence s) {
        return replace(at, at, s);
    }

    public SpannableStringBuilder insert(int at, CharSequence s, int start, int end) {
        return replace(at, at, s, start, end);
    }

    public SpannableStringBuilder delete(int from, int to) {
        return replace(from, to, "");
    }

    public SpannableStringBuilder append(CharSequence s) {
        return replace(length(), length(), s);
    }

    public SpannableStringBuilder append(CharSequence s, int start, int end) {
        return append(s.subSequence(start, end));
    }

    public SpannableStringBuilder append(CharSequence s, Object span, int flags) {
        int from = length();
        append(s);
        setSpan(span, from, length(), flags);
        return this;
    }

    public SpannableStringBuilder append(char c) {
        return append(String.valueOf(c));
    }

    public void clear() {
        replace(0, length(), "");
        spans.clear();
    }

    public void clearSpans() {
        spans.clear();
    }

    public void setFilters(InputFilter[] f) {
        if (f == null) throw new IllegalArgumentException();
        filters = f;
    }

    public InputFilter[] getFilters() {
        return filters;
    }

    public void setSpan(Object o, int from, int to, int flags) {
        spans.set(o, from, to, flags, length());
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
        return b.length();
    }

    public char charAt(int i) {
        return b.charAt(i);
    }

    public CharSequence subSequence(int from, int to) {
        SpannableStringBuilder s = new SpannableStringBuilder(b.substring(from, to));
        s.spans.copy(this, from, to, 0);
        return s;
    }

    public void getChars(int from, int to, char[] out, int at) {
        b.getChars(from, to, out, at);
    }

    public String toString() {
        return b.toString();
    }
}

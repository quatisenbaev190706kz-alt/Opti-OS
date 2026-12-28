package opti;

import android.text.Spanned;
import java.util.ArrayList;

/** What is marked in a text, and where. */
public final class Spans {
    private static final class Mark {
        final Object what;
        int from, to, flags;

        Mark(Object what, int from, int to, int flags) {
            this.what = what;
            this.from = from;
            this.to = to;
            this.flags = flags;
        }
    }

    private final ArrayList<Mark> marks = new ArrayList<Mark>();

    private Mark find(Object o) {
        for (Mark m : marks) if (m.what == o) return m;
        return null;
    }

    public void set(Object o, int from, int to, int flags, int length) {
        if (from < 0 || to < from || to > length) throw new IndexOutOfBoundsException("setSpan (" + from + " ... " + to + ") ends beyond length " + length);
        remove(o);
        marks.add(new Mark(o, from, to, flags));
    }

    public void remove(Object o) {
        Mark m = find(o);
        if (m != null) marks.remove(m);
    }

    public void clear() {
        marks.clear();
    }

    public int start(Object o) {
        Mark m = find(o);
        return m == null ? -1 : m.from;
    }

    public int end(Object o) {
        Mark m = find(o);
        return m == null ? -1 : m.to;
    }

    public int flags(Object o) {
        Mark m = find(o);
        return m == null ? 0 : m.flags;
    }

    public <T> T[] get(int from, int to, Class<T> type) {
        ArrayList<Object> v = new ArrayList<Object>();
        for (Mark m : marks) {
            if (type != null && !type.isInstance(m.what) || m.from > to || m.to < from) continue;
            // Touching is enough only where one of them is empty.
            if (m.from != m.to && from != to && (m.from == to || m.to == from)) continue;
            v.add(m.what);
        }
        @SuppressWarnings("unchecked")
        T[] out = (T[]) java.lang.reflect.Array.newInstance(type == null ? Object.class : type, v.size());
        return v.toArray(out);
    }

    public int next(int from, int limit, Class<?> type) {
        for (Mark m : marks) {
            if (type != null && !type.isInstance(m.what)) continue;
            if (m.from > from && m.from < limit) limit = m.from;
            if (m.to > from && m.to < limit) limit = m.to;
        }
        return limit;
    }

    public boolean isEmpty() {
        return marks.isEmpty();
    }

    /** Takes over the marks of a part of another text. */
    public void copy(CharSequence s, int from, int to, int at) {
        if (!(s instanceof Spanned)) return;
        Spanned t = (Spanned) s;
        for (Object o : t.getSpans(from, to, Object.class)) {
            if (o instanceof android.text.NoCopySpan) continue;
            int a = Math.max(from, t.getSpanStart(o)), b = Math.min(to, t.getSpanEnd(o));
            if (find(o) == null) marks.add(new Mark(o, a - from + at, b - from + at, t.getSpanFlags(o)));
        }
    }

    /** The text from..to was replaced by one of another length. */
    public void replaced(int from, int to, int length) {
        int d = length - (to - from);
        for (int i = marks.size() - 1; i >= 0; i--) {
            Mark m = marks.get(i);
            boolean had = m.from < m.to;
            // Text typed at an edge belongs to the mark if its flags say so.
            boolean startPoint = (m.flags >> 4 & 3) == 2, endPoint = (m.flags & 3) == 2;
            if (from == to) {
                if (m.from > from || m.from == from && startPoint) m.from += d;
                if (m.to > from || m.to == from && endPoint) m.to += d;
                if (m.to < m.from) m.to = m.from;
                continue;
            }
            m.from = m.from >= to ? m.from + d : m.from > from ? from + (startPoint ? length : 0) : m.from;
            m.to = m.to >= to ? m.to + d : m.to > from ? from + (endPoint ? length : 0) : m.to;
            if (m.to < m.from) m.to = m.from;
            if (had && m.from == m.to && (m.flags & 0x33) == Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) marks.remove(i);
        }
    }
}

package android.text;

public interface SpanWatcher extends NoCopySpan {
    void onSpanAdded(Spannable s, Object what, int from, int to);
    void onSpanRemoved(Spannable s, Object what, int from, int to);
    void onSpanChanged(Spannable s, Object what, int oldFrom, int oldTo, int from, int to);
}

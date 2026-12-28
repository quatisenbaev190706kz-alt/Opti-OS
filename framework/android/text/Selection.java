package android.text;

public class Selection {
    private static final class Edge implements NoCopySpan {}

    public static final Object SELECTION_START = new Edge(), SELECTION_END = new Edge();

    private Selection() {}

    public static final int getSelectionStart(CharSequence s) {
        return s instanceof Spanned ? ((Spanned) s).getSpanStart(SELECTION_START) : -1;
    }

    public static final int getSelectionEnd(CharSequence s) {
        return s instanceof Spanned ? ((Spanned) s).getSpanStart(SELECTION_END) : -1;
    }

    public static void setSelection(Spannable s, int from, int to) {
        s.setSpan(SELECTION_START, from, from, Spanned.SPAN_POINT_POINT);
        s.setSpan(SELECTION_END, to, to, Spanned.SPAN_POINT_POINT);
    }

    public static final void setSelection(Spannable s, int at) {
        setSelection(s, at, at);
    }

    public static final void selectAll(Spannable s) {
        setSelection(s, 0, s.length());
    }

    public static final void extendSelection(Spannable s, int to) {
        s.setSpan(SELECTION_END, to, to, Spanned.SPAN_POINT_POINT);
    }

    public static final void removeSelection(Spannable s) {
        s.removeSpan(SELECTION_START);
        s.removeSpan(SELECTION_END);
    }
}

package android.view.inputmethod;

public final class CompletionInfo {
    private final long id;
    private final int at;
    private final CharSequence text, label;

    public CompletionInfo(long id, int at, CharSequence s) {
        this(id, at, s, null);
    }

    public CompletionInfo(long id, int at, CharSequence s, CharSequence label) {
        this.id = id;
        this.at = at;
        text = s;
        this.label = label;
    }

    public long getId() {
        return id;
    }

    public int getPosition() {
        return at;
    }

    public CharSequence getText() {
        return text;
    }

    public CharSequence getLabel() {
        return label;
    }
}

package android.view.inputmethod;

public final class CorrectionInfo {
    private final int at;
    private final CharSequence old, now;

    public CorrectionInfo(int at, CharSequence old, CharSequence now) {
        this.at = at;
        this.old = old;
        this.now = now;
    }

    public int getOffset() {
        return at;
    }

    public CharSequence getOldText() {
        return old;
    }

    public CharSequence getNewText() {
        return now;
    }
}

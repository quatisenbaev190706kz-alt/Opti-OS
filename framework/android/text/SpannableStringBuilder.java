package android.text;

/** Text without spans. */
public class SpannableStringBuilder implements Editable {
    private final StringBuilder b = new StringBuilder();

    public SpannableStringBuilder() {}

    public SpannableStringBuilder(CharSequence s) {
        b.append(s);
    }

    public Editable replace(int from, int to, CharSequence s) {
        b.replace(from, to, s.toString());
        return this;
    }

    public Editable insert(int at, CharSequence s) {
        return replace(at, at, s);
    }

    public Editable delete(int from, int to) {
        return replace(from, to, "");
    }

    public Editable append(CharSequence s) {
        return replace(length(), length(), s);
    }

    public Editable append(char c) {
        return append(String.valueOf(c));
    }

    public void clear() {
        replace(0, length(), "");
    }

    public int length() {
        return b.length();
    }

    public char charAt(int i) {
        return b.charAt(i);
    }

    public CharSequence subSequence(int from, int to) {
        return b.substring(from, to);
    }

    public String toString() {
        return b.toString();
    }
}

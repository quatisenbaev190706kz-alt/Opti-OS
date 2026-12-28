package android.text;

public interface Editable extends CharSequence, GetChars, Spannable, Appendable {
    class Factory {
        private static final Factory INSTANCE = new Factory();

        public static Factory getInstance() {
            return INSTANCE;
        }

        public Editable newEditable(CharSequence s) {
            return new SpannableStringBuilder(s);
        }
    }

    Editable replace(int from, int to, CharSequence s);
    Editable replace(int from, int to, CharSequence s, int start, int end);
    Editable insert(int at, CharSequence s);
    Editable insert(int at, CharSequence s, int start, int end);
    Editable delete(int from, int to);
    Editable append(CharSequence s);
    Editable append(CharSequence s, int start, int end);
    Editable append(char c);
    void clear();
    void clearSpans();
    void setFilters(InputFilter[] f);
    InputFilter[] getFilters();
}

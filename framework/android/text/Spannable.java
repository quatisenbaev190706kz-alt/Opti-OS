package android.text;

public interface Spannable extends Spanned {
    class Factory {
        private static final Factory INSTANCE = new Factory();

        public static Factory getInstance() {
            return INSTANCE;
        }

        public Spannable newSpannable(CharSequence s) {
            return new SpannableString(s);
        }
    }

    void setSpan(Object span, int from, int to, int flags);
    void removeSpan(Object span);
}

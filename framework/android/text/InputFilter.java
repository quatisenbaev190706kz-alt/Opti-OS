package android.text;

public interface InputFilter {
    /** What to put in place of the new text; null to leave it as it is. */
    CharSequence filter(CharSequence s, int start, int end, Spanned into, int from, int to);

    class LengthFilter implements InputFilter {
        private final int max;

        public LengthFilter(int max) {
            this.max = max;
        }

        public int getMax() {
            return max;
        }

        public CharSequence filter(CharSequence s, int start, int end, Spanned into, int from, int to) {
            int room = max - (into.length() - (to - from));
            return room >= end - start ? null : room <= 0 ? "" : s.subSequence(start, start + room);
        }
    }

    class AllCaps implements InputFilter {
        public CharSequence filter(CharSequence s, int start, int end, Spanned into, int from, int to) {
            return s.subSequence(start, end).toString().toUpperCase();
        }
    }
}

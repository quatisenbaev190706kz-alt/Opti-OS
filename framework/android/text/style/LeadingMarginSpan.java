package android.text.style;

public interface LeadingMarginSpan extends ParagraphStyle {
    int getLeadingMargin(boolean first);

    class Standard implements LeadingMarginSpan {
        private final int first, rest;

        public Standard(int first, int rest) {
            this.first = first;
            this.rest = rest;
        }

        public Standard(int all) {
            this(all, all);
        }

        public int getLeadingMargin(boolean f) {
            return f ? first : rest;
        }
    }
}

package android.text.style;

public class BulletSpan implements LeadingMarginSpan {
    public final int gap, color;

    public BulletSpan() {
        this(2);
    }

    public BulletSpan(int gap) {
        this(gap, 0);
    }

    public BulletSpan(int gap, int color) {
        this.gap = gap;
        this.color = color;
    }

    public int getLeadingMargin(boolean first) {
        return 8 + gap;
    }
}

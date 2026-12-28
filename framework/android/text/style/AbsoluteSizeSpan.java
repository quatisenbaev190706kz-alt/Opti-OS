package android.text.style;

import android.text.TextPaint;

public class AbsoluteSizeSpan extends MetricAffectingSpan {
    private final int size;
    private final boolean dip;

    public AbsoluteSizeSpan(int size) {
        this(size, false);
    }

    public AbsoluteSizeSpan(int size, boolean dip) {
        this.size = size;
        this.dip = dip;
    }

    public int getSize() {
        return size;
    }

    public void updateDrawState(TextPaint p) {
        updateMeasureState(p);
    }

    public void updateMeasureState(TextPaint p) {
        p.setTextSize(dip ? opti.Theme.dp(size) : size);
    }
}

package android.text.style;

import android.text.TextPaint;

public class RelativeSizeSpan extends MetricAffectingSpan {
    private final float by;

    public RelativeSizeSpan(float by) {
        this.by = by;
    }

    public float getSizeChange() {
        return by;
    }

    public void updateDrawState(TextPaint p) {
        updateMeasureState(p);
    }

    public void updateMeasureState(TextPaint p) {
        p.setTextSize(p.getTextSize() * by);
    }
}

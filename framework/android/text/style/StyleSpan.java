package android.text.style;

import android.text.TextPaint;

public class StyleSpan extends MetricAffectingSpan {
    private final int style;

    public StyleSpan(int s) {
        style = s;
    }

    public int getStyle() {
        return style;
    }

    public void updateDrawState(TextPaint p) {
        updateMeasureState(p);
    }

    public void updateMeasureState(TextPaint p) {
        p.setTypeface(android.graphics.Typeface.create(p.getTypeface(), style | (p.getTypeface() == null ? 0 : p.getTypeface().getStyle())));
    }
}

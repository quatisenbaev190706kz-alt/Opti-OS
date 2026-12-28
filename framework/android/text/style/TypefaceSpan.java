package android.text.style;

import android.text.TextPaint;

public class TypefaceSpan extends MetricAffectingSpan {
    private final String family;

    public TypefaceSpan(String f) {
        family = f;
    }

    public String getFamily() {
        return family;
    }

    public void updateDrawState(TextPaint p) {
        updateMeasureState(p);
    }

    public void updateMeasureState(TextPaint p) {
        p.setTypeface(android.graphics.Typeface.create(family, p.getTypeface() == null ? 0 : p.getTypeface().getStyle()));
    }
}

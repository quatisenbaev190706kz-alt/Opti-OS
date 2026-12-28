package android.text.style;

import android.text.TextPaint;

public class TextAppearanceSpan extends MetricAffectingSpan {
    private final opti.Attrs a;

    public TextAppearanceSpan(android.content.Context c, int style) {
        a = opti.Attrs.style(c, style);
    }

    public TextAppearanceSpan(android.content.Context c, int style, int colors) {
        this(c, style);
    }

    public void updateDrawState(TextPaint p) {
        updateMeasureState(p);
        if (a != null && a.has("textColor")) p.setColor(a.color("textColor", p.getColor()));
    }

    public void updateMeasureState(TextPaint p) {
        if (a == null) return;
        p.setTextSize(a.real("textSize", p.getTextSize()));
        if (a.has("fontFamily") || a.has("textStyle")) p.setTypeface(android.graphics.Typeface.create(a.str("fontFamily"), a.num("textStyle", 0)));
    }
}

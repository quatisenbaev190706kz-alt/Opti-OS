package android.text.style;

import android.text.TextPaint;

public class SuperscriptSpan extends MetricAffectingSpan {
    public void updateDrawState(TextPaint p) {
        updateMeasureState(p);
    }

    public void updateMeasureState(TextPaint p) {
        p.baselineShift += (int) (p.ascent() / 2);
    }
}

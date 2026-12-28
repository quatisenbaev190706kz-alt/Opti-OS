package android.text.style;

import android.text.TextPaint;

public abstract class ReplacementSpan extends MetricAffectingSpan {
    public abstract int getSize(android.graphics.Paint p, CharSequence s, int from, int to, android.graphics.Paint.FontMetricsInt m);
    public abstract void draw(android.graphics.Canvas c, CharSequence s, int from, int to, float x, int top, int y, int bottom, android.graphics.Paint p);

    public void updateDrawState(TextPaint p) {}
    public void updateMeasureState(TextPaint p) {}
}

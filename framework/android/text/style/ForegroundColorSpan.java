package android.text.style;

import android.text.TextPaint;

public class ForegroundColorSpan extends CharacterStyle implements UpdateAppearance {
    private final int color;

    public ForegroundColorSpan(int c) {
        color = c;
    }

    public int getForegroundColor() {
        return color;
    }

    public void updateDrawState(TextPaint p) {
        p.setColor(color);
    }
}

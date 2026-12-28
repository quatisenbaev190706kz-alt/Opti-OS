package android.text.style;

import android.text.TextPaint;

public class BackgroundColorSpan extends CharacterStyle implements UpdateAppearance {
    private final int color;

    public BackgroundColorSpan(int c) {
        color = c;
    }

    public int getBackgroundColor() {
        return color;
    }

    public void updateDrawState(TextPaint p) {
        p.bgColor = color;
    }
}

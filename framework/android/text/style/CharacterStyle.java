package android.text.style;

import android.text.TextPaint;

public abstract class CharacterStyle {
    public abstract void updateDrawState(TextPaint p);

    public CharacterStyle getUnderlying() {
        return this;
    }

    public static CharacterStyle wrap(final CharacterStyle s) {
        return new CharacterStyle() {
            public void updateDrawState(TextPaint p) {
                s.updateDrawState(p);
            }

            public CharacterStyle getUnderlying() {
                return s;
            }
        };
    }
}

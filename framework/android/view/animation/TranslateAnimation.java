package android.view.animation;

import android.content.Context;
import android.util.AttributeSet;
import opti.Attrs;

public class TranslateAnimation extends Animation {
    private final int[] types = new int[4];
    /** x from and to, y from and to. */
    private final float[] values = new float[4], now = new float[4];

    public TranslateAnimation(Context c, AttributeSet set) {
        super(c, set);
        Attrs a = Attrs.of(c, set, 0, 0);
        String[] names = {"fromXDelta", "toXDelta", "fromYDelta", "toYDelta"};
        for (int i = 0; i < 4; i++) {
            Description d = Description.parse(a, names[i], 0);
            types[i] = d.type;
            values[i] = d.value;
        }
    }

    public TranslateAnimation(float x0, float x1, float y0, float y1) {
        this(ABSOLUTE, x0, ABSOLUTE, x1, ABSOLUTE, y0, ABSOLUTE, y1);
    }

    public TranslateAnimation(int tx0, float x0, int tx1, float x1, int ty0, float y0, int ty1, float y1) {
        types[0] = tx0;
        types[1] = tx1;
        types[2] = ty0;
        types[3] = ty1;
        values[0] = now[0] = x0;
        values[1] = now[1] = x1;
        values[2] = now[2] = y0;
        values[3] = now[3] = y1;
    }

    public void initialize(int w, int h, int pw, int ph) {
        super.initialize(w, h, pw, ph);
        for (int i = 0; i < 4; i++) now[i] = resolveSize(types[i], values[i], i < 2 ? w : h, i < 2 ? pw : ph);
    }

    protected void applyTransformation(float t, Transformation out) {
        out.getMatrix().setTranslate(now[0] + (now[1] - now[0]) * t, now[2] + (now[3] - now[2]) * t);
    }
}

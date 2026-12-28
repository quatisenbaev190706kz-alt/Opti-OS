package android.view.animation;

import android.content.Context;
import android.util.AttributeSet;
import opti.Attrs;

public class CycleInterpolator extends BaseInterpolator {
    private final float cycles;

    public CycleInterpolator(float n) {
        cycles = n;
    }

    public CycleInterpolator(Context c, AttributeSet a) {
        this(Attrs.of(c, a, 0, 0).real("cycles", 1));
    }

    public float getInterpolation(float t) {
        return (float) Math.sin(2 * cycles * Math.PI * t);
    }
}

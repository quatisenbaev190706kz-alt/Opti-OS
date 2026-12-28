package android.view.animation;

import android.content.Context;
import android.util.AttributeSet;
import opti.Attrs;

public class AnticipateOvershootInterpolator extends BaseInterpolator {
    private final float tension;

    public AnticipateOvershootInterpolator() {
        this(2);
    }

    public AnticipateOvershootInterpolator(float tension) {
        this(tension, 1.5f);
    }

    public AnticipateOvershootInterpolator(float tension, float extra) {
        this.tension = tension * extra;
    }

    public AnticipateOvershootInterpolator(Context c, AttributeSet a) {
        this(Attrs.of(c, a, 0, 0).real("tension", 2), Attrs.of(c, a, 0, 0).real("extraTension", 1.5f));
    }

    public float getInterpolation(float t) {
        t *= 2;
        if (t < 1) return t * t * ((tension + 1) * t - tension) / 2;
        t -= 2;
        return (t * t * ((tension + 1) * t + tension) + 2) / 2;
    }
}

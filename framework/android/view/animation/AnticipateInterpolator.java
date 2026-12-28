package android.view.animation;

import android.content.Context;
import android.util.AttributeSet;
import opti.Attrs;

public class AnticipateInterpolator extends BaseInterpolator {
    private final float tension;

    public AnticipateInterpolator() {
        this(2);
    }

    public AnticipateInterpolator(float tension) {
        this.tension = tension;
    }

    public AnticipateInterpolator(Context c, AttributeSet a) {
        this(Attrs.of(c, a, 0, 0).real("tension", 2));
    }

    public float getInterpolation(float t) {
        return t * t * ((tension + 1) * t - tension);
    }
}

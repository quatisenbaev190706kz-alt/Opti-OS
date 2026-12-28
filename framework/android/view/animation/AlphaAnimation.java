package android.view.animation;

import android.content.Context;
import android.util.AttributeSet;
import opti.Attrs;

public class AlphaAnimation extends Animation {
    private final float from, to;

    public AlphaAnimation(Context c, AttributeSet set) {
        super(c, set);
        Attrs a = Attrs.of(c, set, 0, 0);
        from = a.real("fromAlpha", 1);
        to = a.real("toAlpha", 1);
    }

    public AlphaAnimation(float from, float to) {
        this.from = from;
        this.to = to;
    }

    protected void applyTransformation(float t, Transformation out) {
        out.setAlpha(from + (to - from) * t);
    }

    public boolean willChangeTransformationMatrix() {
        return false;
    }

    public boolean willChangeBounds() {
        return false;
    }
}

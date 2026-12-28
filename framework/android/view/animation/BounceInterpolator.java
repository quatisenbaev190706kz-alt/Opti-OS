package android.view.animation;

import android.content.Context;
import android.util.AttributeSet;

public class BounceInterpolator extends BaseInterpolator {
    public BounceInterpolator() {}
    public BounceInterpolator(Context c, AttributeSet a) {}

    private static float hop(float t) {
        return t * t * 8;
    }

    public float getInterpolation(float t) {
        t *= 1.1226f;
        if (t < 0.3535f) return hop(t);
        if (t < 0.7408f) return hop(t - 0.54719f) + 0.7f;
        if (t < 0.9644f) return hop(t - 0.8526f) + 0.9f;
        return hop(t - 1.0435f) + 0.95f;
    }
}

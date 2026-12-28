package android.view.animation;

import android.content.Context;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.util.AttributeSet;
import opti.Attrs;

/** The y of a curve from (0, 0) to (1, 1) at an x. */
public class PathInterpolator extends BaseInterpolator {
    private static final int N = 200;
    private final float[] xs = new float[N + 1], ys = new float[N + 1];

    public PathInterpolator(Path p) {
        sample(p);
    }

    public PathInterpolator(float x, float y) {
        Path p = new Path();
        p.quadTo(x, y, 1, 1);
        sample(p);
    }

    public PathInterpolator(float x1, float y1, float x2, float y2) {
        cubic(x1, y1, x2, y2);
    }

    public PathInterpolator(Context c, AttributeSet set) {
        Attrs a = Attrs.of(c, set, 0, 0);
        if (a.str("pathData") != null) sample(opti.Vector.parse(a.str("pathData")));
        else if (a.has("controlX2")) cubic(a.real("controlX1", 0), a.real("controlY1", 0), a.real("controlX2", 1), a.real("controlY2", 1));
        else {
            float x = a.real("controlX1", 0), y = a.real("controlY1", 0);
            cubic(x * 2 / 3, y * 2 / 3, (1 + 2 * x) / 3, (1 + 2 * y) / 3);
        }
    }

    private void cubic(float x1, float y1, float x2, float y2) {
        for (int i = 0; i <= N; i++) {
            float t = i / (float) N, u = 1 - t;
            xs[i] = 3 * u * u * t * x1 + 3 * u * t * t * x2 + t * t * t;
            ys[i] = 3 * u * u * t * y1 + 3 * u * t * t * y2 + t * t * t;
        }
    }

    private void sample(Path p) {
        PathMeasure m = new PathMeasure(p, false);
        float[] at = new float[2];
        for (int i = 0; i <= N; i++) {
            m.getPosTan(m.getLength() * i / N, at, null);
            xs[i] = at[0];
            ys[i] = at[1];
        }
    }

    public float getInterpolation(float t) {
        if (t <= 0) return 0;
        if (t >= 1) return 1;
        int lo = 0, hi = N;
        while (hi - lo > 1) {
            int mid = (lo + hi) / 2;
            if (xs[mid] <= t) lo = mid;
            else hi = mid;
        }
        float span = xs[hi] - xs[lo];
        return span <= 0 ? ys[lo] : ys[lo] + (t - xs[lo]) / span * (ys[hi] - ys[lo]);
    }
}

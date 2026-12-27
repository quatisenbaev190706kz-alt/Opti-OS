package android.view.animation;

public class DecelerateInterpolator implements Interpolator {
    private final float factor;

    public DecelerateInterpolator() {
        this(1);
    }

    public DecelerateInterpolator(float factor) {
        this.factor = factor;
    }

    public float getInterpolation(float t) {
        return 1 - (float) Math.pow(1 - t, 2 * factor);
    }
}

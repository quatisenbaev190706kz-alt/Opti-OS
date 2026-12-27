package android.view.animation;

public class OvershootInterpolator implements Interpolator {
    private final float tension;

    public OvershootInterpolator() {
        this(2);
    }

    public OvershootInterpolator(float tension) {
        this.tension = tension;
    }

    public float getInterpolation(float t) {
        t -= 1;
        return t * t * ((tension + 1) * t + tension) + 1;
    }
}

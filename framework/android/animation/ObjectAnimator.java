package android.animation;

import android.view.View;

/** Animates the usual properties of a View. */
public final class ObjectAnimator extends ValueAnimator {
    private final Object target;
    private final String property;

    private ObjectAnimator(Object target, String property) {
        this.target = target;
        this.property = property;
    }

    public static ObjectAnimator ofFloat(Object target, String property, float... v) {
        ObjectAnimator a = new ObjectAnimator(target, property);
        View w = (View) target;
        if (v.length == 1) v = new float[] {a.get(w), v[0]};
        a.setFloatValues(v);
        return a;
    }

    public ObjectAnimator setDuration(long ms) {
        super.setDuration(ms);
        return this;
    }

    private float get(View v) {
        switch (property) {
            case "alpha": return v.getAlpha();
            case "translationX": return v.getTranslationX();
            case "translationY": return v.getTranslationY();
            case "scaleX": return v.getScaleX();
            case "scaleY": return v.getScaleY();
            case "rotation": return v.getRotation();
            case "x": return v.getX();
            case "y": return v.getY();
        }
        throw new UnsupportedOperationException("ObjectAnimator for the property " + property);
    }

    void update() {
        float f = (Float) getAnimatedValue();
        View v = (View) target;
        switch (property) {
            case "alpha": v.setAlpha(f); break;
            case "translationX": v.setTranslationX(f); break;
            case "translationY": v.setTranslationY(f); break;
            case "scaleX": v.setScaleX(f); break;
            case "scaleY": v.setScaleY(f); break;
            case "rotation": v.setRotation(f); break;
            case "x": v.setX(f); break;
            case "y": v.setY(f); break;
            default: get(v);
        }
        super.update();
    }
}

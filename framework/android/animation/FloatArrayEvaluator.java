package android.animation;

public class FloatArrayEvaluator implements TypeEvaluator<float[]> {
    private final float[] reuse;

    public FloatArrayEvaluator() {
        this(null);
    }

    public FloatArrayEvaluator(float[] l) {
        reuse = l;
    }

    public float[] evaluate(float f, float[] a, float[] b) {
        float[] r = reuse == null ? new float[a.length] : reuse;
        for (int i = 0; i < r.length; i++) r[i] = a[i] + f * (b[i] - a[i]);
        return r;
    }
}

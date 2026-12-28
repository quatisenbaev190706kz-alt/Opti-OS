package android.animation;

public class IntArrayEvaluator implements TypeEvaluator<int[]> {
    private final int[] reuse;

    public IntArrayEvaluator() {
        this(null);
    }

    public IntArrayEvaluator(int[] l) {
        reuse = l;
    }

    public int[] evaluate(float f, int[] a, int[] b) {
        int[] r = reuse == null ? new int[a.length] : reuse;
        for (int i = 0; i < r.length; i++) r[i] = (int) (a[i] + f * (b[i] - a[i]));
        return r;
    }
}

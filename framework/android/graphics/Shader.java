package android.graphics;

/** Colours by place. */
public class Shader {
    public enum TileMode { CLAMP, REPEAT, MIRROR }

    // For Canvas, as in opti.Native.shade.
    int kind, tileX, tileY;
    int[] colors;
    float[] at;
    Bitmap bitmap;
    private Matrix local;
    /** From where the gradient runs from 0 to 1 to where the app wants it. */
    Matrix unit = new Matrix();

    public boolean getLocalMatrix(Matrix m) {
        if (local != null) m.set(local);
        return local != null;
    }

    public void setLocalMatrix(Matrix m) {
        local = m == null || m.isIdentity() ? null : new Matrix(m);
    }

    Matrix opti$unit() {
        if (local == null) return unit;
        Matrix m = new Matrix(local);
        m.preConcat(unit);
        return m;
    }

    void colors(int[] c, float[] at, TileMode m) {
        if (c.length < 2) throw new IllegalArgumentException("needs >= 2 number of colors");
        if (at != null && at.length != c.length) throw new IllegalArgumentException("color and position arrays must be of equal length");
        colors = c.clone();
        this.at = at == null ? null : at.clone();
        tileX = m.ordinal();
    }
}

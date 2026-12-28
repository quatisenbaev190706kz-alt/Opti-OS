package android.graphics;

public class Matrix {
    public static final int MSCALE_X = 0, MSKEW_X = 1, MTRANS_X = 2, MSKEW_Y = 3, MSCALE_Y = 4, MTRANS_Y = 5, MPERSP_0 = 6, MPERSP_1 = 7, MPERSP_2 = 8;

    public enum ScaleToFit { FILL, START, CENTER, END }

    final float[] v = {1, 0, 0, 0, 1, 0, 0, 0, 1};

    public Matrix() {}

    public Matrix(Matrix m) {
        set(m);
    }

    public void set(Matrix m) {
        if (m == null) reset();
        else System.arraycopy(m.v, 0, v, 0, 9);
    }

    public void reset() {
        setValues(new float[] {1, 0, 0, 0, 1, 0, 0, 0, 1});
    }

    public void getValues(float[] out) {
        System.arraycopy(v, 0, out, 0, 9);
    }

    public void setValues(float[] in) {
        System.arraycopy(in, 0, v, 0, 9);
    }

    public boolean isIdentity() {
        return equals(new Matrix());
    }

    public boolean isAffine() {
        return v[6] == 0 && v[7] == 0 && v[8] == 1;
    }

    public boolean rectStaysRect() {
        return v[1] == 0 && v[3] == 0 || v[0] == 0 && v[4] == 0;
    }

    /** a, b, c, d, e, f as opti.Native has them. */
    public float[] opti$six() {
        return new float[] {v[0], v[3], v[1], v[4], v[2], v[5]};
    }

    // a after b
    private static void mul(float[] a, float[] b, float[] out) {
        float[] r = new float[9];
        for (int i = 0; i < 9; i++) r[i] = a[i / 3 * 3] * b[i % 3] + a[i / 3 * 3 + 1] * b[i % 3 + 3] + a[i / 3 * 3 + 2] * b[i % 3 + 6];
        System.arraycopy(r, 0, out, 0, 9);
    }

    public boolean setConcat(Matrix a, Matrix b) {
        mul(a.v, b.v, v);
        return true;
    }

    public boolean preConcat(Matrix m) {
        mul(v, m.v, v);
        return true;
    }

    public boolean postConcat(Matrix m) {
        mul(m.v, v, v);
        return true;
    }

    public void setTranslate(float x, float y) {
        setValues(new float[] {1, 0, x, 0, 1, y, 0, 0, 1});
    }

    public void setScale(float x, float y) {
        setValues(new float[] {x, 0, 0, 0, y, 0, 0, 0, 1});
    }

    public void setScale(float x, float y, float px, float py) {
        setValues(new float[] {x, 0, px - x * px, 0, y, py - y * py, 0, 0, 1});
    }

    public void setSinCos(float s, float c, float px, float py) {
        setValues(new float[] {c, -s, s * py + (1 - c) * px, s, c, -s * px + (1 - c) * py, 0, 0, 1});
    }

    public void setSinCos(float s, float c) {
        setSinCos(s, c, 0, 0);
    }

    public void setRotate(float d) {
        setRotate(d, 0, 0);
    }

    public void setRotate(float d, float px, float py) {
        double r = Math.toRadians(d);
        float s = d % 180 == 0 ? 0 : (float) Math.sin(r), c = d % 180 == 90 || d % 180 == -90 ? 0 : (float) Math.cos(r);
        setSinCos(s, c, px, py);
    }

    public void setSkew(float x, float y) {
        setValues(new float[] {1, x, 0, y, 1, 0, 0, 0, 1});
    }

    public void setSkew(float x, float y, float px, float py) {
        setValues(new float[] {1, x, -x * py, y, 1, -y * px, 0, 0, 1});
    }

    private boolean pre(Matrix m) {
        return preConcat(m);
    }

    private boolean post(Matrix m) {
        return postConcat(m);
    }

    private static Matrix scale(float x, float y, float px, float py) {
        Matrix m = new Matrix();
        m.setScale(x, y, px, py);
        return m;
    }

    private static Matrix rotate(float d, float px, float py) {
        Matrix m = new Matrix();
        m.setRotate(d, px, py);
        return m;
    }

    private static Matrix skew(float x, float y, float px, float py) {
        Matrix m = new Matrix();
        m.setSkew(x, y, px, py);
        return m;
    }

    private static Matrix move(float x, float y) {
        Matrix m = new Matrix();
        m.setTranslate(x, y);
        return m;
    }

    public boolean preTranslate(float x, float y) {
        return pre(move(x, y));
    }

    public boolean postTranslate(float x, float y) {
        return post(move(x, y));
    }

    public boolean preScale(float x, float y) {
        return pre(scale(x, y, 0, 0));
    }

    public boolean preScale(float x, float y, float px, float py) {
        return pre(scale(x, y, px, py));
    }

    public boolean postScale(float x, float y) {
        return post(scale(x, y, 0, 0));
    }

    public boolean postScale(float x, float y, float px, float py) {
        return post(scale(x, y, px, py));
    }

    public boolean preRotate(float d) {
        return pre(rotate(d, 0, 0));
    }

    public boolean preRotate(float d, float px, float py) {
        return pre(rotate(d, px, py));
    }

    public boolean postRotate(float d) {
        return post(rotate(d, 0, 0));
    }

    public boolean postRotate(float d, float px, float py) {
        return post(rotate(d, px, py));
    }

    public boolean preSkew(float x, float y) {
        return pre(skew(x, y, 0, 0));
    }

    public boolean preSkew(float x, float y, float px, float py) {
        return pre(skew(x, y, px, py));
    }

    public boolean postSkew(float x, float y) {
        return post(skew(x, y, 0, 0));
    }

    public boolean postSkew(float x, float y, float px, float py) {
        return post(skew(x, y, px, py));
    }

    public boolean setRectToRect(RectF a, RectF b, ScaleToFit f) {
        if (a.isEmpty()) {
            reset();
            return false;
        }
        float x = b.width() / a.width(), y = b.height() / a.height();
        if (f != ScaleToFit.FILL) x = y = Math.min(x, y);
        float dx = b.left - a.left * x, dy = b.top - a.top * y, by = f == ScaleToFit.CENTER ? 0.5f : f == ScaleToFit.END ? 1 : 0;
        dx += (b.width() - a.width() * x) * by;
        dy += (b.height() - a.height() * y) * by;
        setValues(new float[] {x, 0, dx, 0, y, dy, 0, 0, 1});
        return true;
    }

    /** Up to three points; the fourth, for perspective, is left out. */
    public boolean setPolyToPoly(float[] a, int ai, float[] b, int bi, int n) {
        reset();
        if (n == 0) return true;
        if (n == 1) {
            setTranslate(b[bi] - a[ai], b[bi + 1] - a[ai + 1]);
            return true;
        }
        Matrix p = basis(a, ai, n), q = basis(b, bi, n), back = new Matrix();
        if (!p.invert(back)) return false;
        setConcat(q, back);
        return true;
    }

    private static Matrix basis(float[] a, int i, int n) {
        float x = a[i], y = a[i + 1], ux = a[i + 2] - x, uy = a[i + 3] - y, vx = -uy, vy = ux;
        if (n > 2) {
            int last = n == 3 ? i + 4 : i + 6;
            vx = a[last] - x;
            vy = a[last + 1] - y;
        }
        Matrix m = new Matrix();
        m.setValues(new float[] {ux, vx, x, uy, vy, y, 0, 0, 1});
        return m;
    }

    public boolean invert(Matrix out) {
        double a = v[0], b = v[1], c = v[2], d = v[3], e = v[4], f = v[5], g = v[6], h = v[7], i = v[8];
        double A = e * i - f * h, B = f * g - d * i, C = d * h - e * g, det = a * A + b * B + c * C;
        if (Math.abs(det) < 1e-12) return false;
        if (out == null) return true;
        double[] r = {A, c * h - b * i, b * f - c * e, B, a * i - c * g, c * d - a * f, C, b * g - a * h, a * e - b * d};
        for (int k = 0; k < 9; k++) out.v[k] = (float) (r[k] / det);
        return true;
    }

    public void mapPoints(float[] out, int oi, float[] in, int ii, int n) {
        float[] r = new float[n * 2];
        for (int k = 0; k < n; k++) {
            float x = in[ii + k * 2], y = in[ii + k * 2 + 1], w = v[6] * x + v[7] * y + v[8];
            if (w == 0) w = 1;
            r[k * 2] = (v[0] * x + v[1] * y + v[2]) / w;
            r[k * 2 + 1] = (v[3] * x + v[4] * y + v[5]) / w;
        }
        System.arraycopy(r, 0, out, oi, r.length);
    }

    public void mapPoints(float[] out, float[] in) {
        mapPoints(out, 0, in, 0, in.length / 2);
    }

    public void mapPoints(float[] p) {
        mapPoints(p, p);
    }

    public void mapVectors(float[] out, float[] in) {
        for (int k = 0; k + 1 < in.length; k += 2) {
            float x = in[k], y = in[k + 1];
            out[k] = v[0] * x + v[1] * y;
            out[k + 1] = v[3] * x + v[4] * y;
        }
    }

    public void mapVectors(float[] p) {
        mapVectors(p, p);
    }

    public boolean mapRect(RectF out, RectF in) {
        float[] p = {in.left, in.top, in.right, in.top, in.right, in.bottom, in.left, in.bottom};
        mapPoints(p);
        out.set(Math.min(Math.min(p[0], p[2]), Math.min(p[4], p[6])), Math.min(Math.min(p[1], p[3]), Math.min(p[5], p[7])),
            Math.max(Math.max(p[0], p[2]), Math.max(p[4], p[6])), Math.max(Math.max(p[1], p[3]), Math.max(p[5], p[7])));
        return rectStaysRect();
    }

    public boolean mapRect(RectF r) {
        return mapRect(r, r);
    }

    public float mapRadius(float r) {
        return (float) (r * Math.sqrt(Math.abs(v[0] * v[4] - v[1] * v[3])));
    }

    public boolean equals(Object o) {
        return o instanceof Matrix && java.util.Arrays.equals(v, ((Matrix) o).v);
    }

    public int hashCode() {
        return 44;
    }

    public String toString() {
        return "Matrix{[" + v[0] + ", " + v[1] + ", " + v[2] + "][" + v[3] + ", " + v[4] + ", " + v[5] + "][" + v[6] + ", " + v[7] + ", " + v[8] + "]}";
    }

    public String toShortString() {
        return toString().substring(6);
    }
}

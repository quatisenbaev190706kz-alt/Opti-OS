package android.graphics;

public class ColorMatrix {
    private final float[] m = new float[20];

    public ColorMatrix() {
        reset();
    }

    public ColorMatrix(float[] v) {
        set(v);
    }

    public ColorMatrix(ColorMatrix c) {
        set(c);
    }

    public final float[] getArray() {
        return m;
    }

    public void reset() {
        for (int i = 0; i < 20; i++) m[i] = i % 6 == 0 ? 1 : 0;
    }

    public void set(ColorMatrix c) {
        set(c.m);
    }

    public void set(float[] v) {
        System.arraycopy(v, 0, m, 0, 20);
    }

    public void setScale(float r, float g, float b, float a) {
        reset();
        m[0] = r;
        m[6] = g;
        m[12] = b;
        m[18] = a;
    }

    public void setRotate(int axis, float degrees) {
        reset();
        float c = (float) Math.cos(Math.toRadians(degrees)), s = (float) Math.sin(Math.toRadians(degrees));
        int i = (axis + 1) % 3, j = (axis + 2) % 3;
        m[i * 5 + i] = m[j * 5 + j] = c;
        m[i * 5 + j] = s;
        m[j * 5 + i] = -s;
    }

    public void setSaturation(float s) {
        reset();
        float r = 0.213f * (1 - s), g = 0.715f * (1 - s), b = 0.072f * (1 - s);
        for (int i = 0; i < 3; i++) {
            m[i * 5] = r + (i == 0 ? s : 0);
            m[i * 5 + 1] = g + (i == 1 ? s : 0);
            m[i * 5 + 2] = b + (i == 2 ? s : 0);
        }
    }

    public void setConcat(ColorMatrix a, ColorMatrix b) {
        float[] r = new float[20];
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 5; j++) {
                for (int k = 0; k < 4; k++) r[i * 5 + j] += a.m[i * 5 + k] * b.m[k * 5 + j];
                if (j == 4) r[i * 5 + 4] += a.m[i * 5 + 4];
            }
        }
        set(r);
    }

    public void preConcat(ColorMatrix c) {
        setConcat(this, c);
    }

    public void postConcat(ColorMatrix c) {
        setConcat(c, this);
    }
}

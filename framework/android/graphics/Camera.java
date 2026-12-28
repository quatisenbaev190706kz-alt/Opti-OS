package android.graphics;

/** Turns in space, seen without perspective. */
public class Camera {
    private float rx, ry, rz, x, y, z;
    private final java.util.ArrayList<float[]> saved = new java.util.ArrayList<float[]>();

    public void save() {
        saved.add(new float[] {rx, ry, rz, x, y, z});
    }

    public void restore() {
        float[] v = saved.remove(saved.size() - 1);
        rx = v[0];
        ry = v[1];
        rz = v[2];
        x = v[3];
        y = v[4];
        z = v[5];
    }

    public void translate(float x, float y, float z) {
        this.x += x;
        this.y += y;
        this.z += z;
    }

    public void rotateX(float d) {
        rx += d;
    }

    public void rotateY(float d) {
        ry += d;
    }

    public void rotateZ(float d) {
        rz += d;
    }

    public void rotate(float x, float y, float z) {
        rx += x;
        ry += y;
        rz += z;
    }

    public void setLocation(float x, float y, float z) {}

    public void getMatrix(Matrix m) {
        // The eye is 576 units away.
        float by = 576 / Math.max(1, 576 + z);
        m.setScale((float) Math.cos(Math.toRadians(ry)) * by, (float) Math.cos(Math.toRadians(rx)) * by);
        m.postRotate(-rz);
        m.postTranslate(x, -y);
    }

    public void applyToCanvas(Canvas c) {
        Matrix m = new Matrix();
        getMatrix(m);
        c.concat(m);
    }
}

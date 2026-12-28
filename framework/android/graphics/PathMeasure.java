package android.graphics;

public class PathMeasure {
    public static final int POSITION_MATRIX_FLAG = 1, TANGENT_MATRIX_FLAG = 2;

    private Path path;
    private boolean force;
    private int contour;
    /** The points of the contour and how far along each is. */
    private float[] x = {}, y = {}, d = {};

    public PathMeasure() {}

    public PathMeasure(Path p, boolean closed) {
        setPath(p, closed);
    }

    public void setPath(Path p, boolean closed) {
        path = p;
        force = closed;
        contour = -1;
        nextContour();
    }

    public boolean nextContour() {
        x = y = d = new float[0];
        if (path == null || ++contour >= path.starts.size()) return false;
        int at = path.starts.get(contour), n = path.counts()[contour];
        boolean close = isClosed() && n > 1;
        int m = close ? n + 1 : n;
        x = new float[m];
        y = new float[m];
        d = new float[m];
        for (int i = 0; i < m; i++) {
            x[i] = path.points[at + i % n * 2];
            y[i] = path.points[at + i % n * 2 + 1];
            if (i > 0) d[i] = d[i - 1] + (float) Math.hypot(x[i] - x[i - 1], y[i] - y[i - 1]);
        }
        return true;
    }

    public float getLength() {
        return d.length == 0 ? 0 : d[d.length - 1];
    }

    public boolean isClosed() {
        return force || path != null && contour < path.closed.size() && path.closed.get(contour);
    }

    public boolean getPosTan(float at, float[] pos, float[] tan) {
        if (d.length < 2) return false;
        at = Math.max(0, Math.min(at, getLength()));
        int i = 1;
        while (i + 1 < d.length && d[i] < at) i++;
        float len = d[i] - d[i - 1], t = len == 0 ? 0 : (at - d[i - 1]) / len;
        if (pos != null) {
            pos[0] = x[i - 1] + (x[i] - x[i - 1]) * t;
            pos[1] = y[i - 1] + (y[i] - y[i - 1]) * t;
        }
        if (tan != null) {
            tan[0] = len == 0 ? 1 : (x[i] - x[i - 1]) / len;
            tan[1] = len == 0 ? 0 : (y[i] - y[i - 1]) / len;
        }
        return true;
    }

    public boolean getMatrix(float at, Matrix m, int flags) {
        float[] p = new float[2], t = new float[2];
        if (!getPosTan(at, p, t)) return false;
        m.reset();
        if ((flags & TANGENT_MATRIX_FLAG) != 0) m.setSinCos(t[1], t[0]);
        if ((flags & POSITION_MATRIX_FLAG) != 0) m.postTranslate(p[0], p[1]);
        return true;
    }

    public boolean getSegment(float from, float to, Path out, boolean move) {
        from = Math.max(0, from);
        to = Math.min(getLength(), to);
        float[] p = new float[2];
        if (from >= to || !getPosTan(from, p, null)) return false;
        if (move) out.moveTo(p[0], p[1]);
        else out.lineTo(p[0], p[1]);
        for (int i = 0; i < d.length; i++) if (d[i] > from && d[i] < to) out.lineTo(x[i], y[i]);
        getPosTan(to, p, null);
        out.lineTo(p[0], p[1]);
        return true;
    }
}

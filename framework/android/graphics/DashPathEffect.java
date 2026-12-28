package android.graphics;

public class DashPathEffect extends PathEffect {
    private final float[] v;
    private final float phase;

    public DashPathEffect(float[] intervals, float phase) {
        v = intervals.clone();
        this.phase = phase;
    }

    Path apply(Path p) {
        float sum = 0;
        for (float f : v) sum += f;
        Path out = new Path();
        if (sum <= 0) return p;
        PathMeasure m = new PathMeasure(p, false);
        do {
            float at = -(phase % sum + sum) % sum;
            for (int i = 0; at < m.getLength(); i = (i + 1) % v.length) {
                if (i % 2 == 0 && at + v[i] > 0) m.getSegment(Math.max(0, at), at + v[i], out, true);
                at += v[i];
            }
        } while (m.nextContour());
        return out;
    }
}

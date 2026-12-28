package android.graphics;

public class CornerPathEffect extends PathEffect {
    private final float radius;

    public CornerPathEffect(float r) {
        radius = r;
    }

    Path apply(Path p) {
        Path out = new Path();
        int[] counts = p.counts();
        for (int o = 0, at = 0; o < counts.length; at += counts[o++] * 2) {
            int n = counts[o];
            boolean closed = p.closed.get(o);
            for (int i = 0; i < n; i++) {
                float x = p.points[at + i * 2], y = p.points[at + i * 2 + 1];
                if (!closed && (i == 0 || i == n - 1)) {
                    if (i == 0) out.moveTo(x, y);
                    else out.lineTo(x, y);
                    continue;
                }
                int a = at + (i + n - 1) % n * 2, b = at + (i + 1) % n * 2;
                float ax = p.points[a] - x, ay = p.points[a + 1] - y, bx = p.points[b] - x, by = p.points[b + 1] - y;
                float la = Math.max(1e-3f, (float) Math.hypot(ax, ay)), lb = Math.max(1e-3f, (float) Math.hypot(bx, by));
                float ra = Math.min(radius, la / 2) / la, rb = Math.min(radius, lb / 2) / lb;
                if (i == 0) out.moveTo(x + ax * ra, y + ay * ra);
                else out.lineTo(x + ax * ra, y + ay * ra);
                out.quadTo(x, y, x + bx * rb, y + by * rb);
            }
            if (closed) out.close();
        }
        return out;
    }
}

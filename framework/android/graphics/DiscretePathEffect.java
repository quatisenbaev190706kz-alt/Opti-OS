package android.graphics;

public class DiscretePathEffect extends PathEffect {
    private final float length, deviation;

    public DiscretePathEffect(float length, float deviation) {
        this.length = length;
        this.deviation = deviation;
    }

    Path apply(Path p) {
        Path out = new Path();
        PathMeasure m = new PathMeasure(p, false);
        java.util.Random r = new java.util.Random(1);
        float[] at = new float[2];
        do {
            boolean first = true;
            for (float d = 0; d <= m.getLength(); d += Math.max(1, length)) {
                m.getPosTan(d, at, null);
                at[0] += (r.nextFloat() * 2 - 1) * deviation;
                at[1] += (r.nextFloat() * 2 - 1) * deviation;
                if (first) out.moveTo(at[0], at[1]);
                else out.lineTo(at[0], at[1]);
                first = false;
            }
        } while (m.nextContour());
        return out;
    }
}

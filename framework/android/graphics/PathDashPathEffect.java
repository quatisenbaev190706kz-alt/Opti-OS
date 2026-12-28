package android.graphics;

public class PathDashPathEffect extends PathEffect {
    public enum Style { TRANSLATE, ROTATE, MORPH }

    private final Path stamp;
    private final float advance, phase;
    private final Style style;

    public PathDashPathEffect(Path p, float advance, float phase, Style s) {
        stamp = p;
        this.advance = advance;
        this.phase = phase;
        style = s;
    }

    Path apply(Path p) {
        Path out = new Path();
        PathMeasure m = new PathMeasure(p, false);
        float[] at = new float[2], way = new float[2];
        do {
            for (float d = (phase % advance + advance) % advance; d < m.getLength(); d += advance) {
                m.getPosTan(d, at, way);
                Matrix t = new Matrix();
                if (style != Style.TRANSLATE) t.setSinCos(way[1], way[0]);
                t.postTranslate(at[0], at[1]);
                out.addPath(stamp, t);
            }
        } while (m.nextContour());
        return out;
    }
}

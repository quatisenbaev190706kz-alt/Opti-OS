package android.graphics;

public class SumPathEffect extends PathEffect {
    private final PathEffect a, b;

    public SumPathEffect(PathEffect a, PathEffect b) {
        this.a = a;
        this.b = b;
    }

    Path apply(Path p) {
        Path out = new Path(a.apply(p));
        out.addPath(b.apply(p));
        return out;
    }
}

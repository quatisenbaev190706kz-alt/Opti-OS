package android.graphics;

public class ComposePathEffect extends PathEffect {
    private final PathEffect outer, inner;

    public ComposePathEffect(PathEffect outer, PathEffect inner) {
        this.outer = outer;
        this.inner = inner;
    }

    Path apply(Path p) {
        return outer.apply(inner.apply(p));
    }
}

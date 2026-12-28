package android.graphics.drawable.shapes;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

public class PathShape extends Shape {
    private final Path path;
    private final float w, h;

    public PathShape(Path p, float w, float h) {
        path = p;
        this.w = w;
        this.h = h;
    }

    public void draw(Canvas c, Paint p) {
        c.save();
        c.scale(getWidth() / w, getHeight() / h);
        c.drawPath(path, p);
        c.restore();
    }
}

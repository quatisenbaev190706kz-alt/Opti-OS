package android.graphics.drawable.shapes;

import android.graphics.Canvas;
import android.graphics.Paint;

public abstract class Shape implements Cloneable {
    private float width, height;

    public final float getWidth() {
        return width;
    }

    public final float getHeight() {
        return height;
    }

    public abstract void draw(Canvas c, Paint p);

    public final void resize(float w, float h) {
        w = Math.max(0, w);
        h = Math.max(0, h);
        if (w == width && h == height) return;
        width = w;
        height = h;
        onResize(w, h);
    }

    public boolean hasAlpha() {
        return true;
    }

    protected void onResize(float w, float h) {}

    public Shape clone() throws CloneNotSupportedException {
        return (Shape) super.clone();
    }
}

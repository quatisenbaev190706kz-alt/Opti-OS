package android.view;

import android.graphics.Point;
import android.util.DisplayMetrics;

public final class Display {
    public void getSize(Point p) {
        p.set(opti.Host.width, opti.Host.height);
    }

    public void getRealSize(Point p) {
        getSize(p);
    }

    public void getMetrics(DisplayMetrics m) {
        m.setTo(android.content.res.Resources.getSystem().getDisplayMetrics());
    }

    public void getRealMetrics(DisplayMetrics m) {
        getMetrics(m);
    }

    public int getWidth() {
        return opti.Host.width;
    }

    public int getHeight() {
        return opti.Host.height;
    }

    public int getRotation() {
        return 0;
    }

    public float getRefreshRate() {
        return 60;
    }
}

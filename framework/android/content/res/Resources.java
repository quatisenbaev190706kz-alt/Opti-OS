package android.content.res;

import android.graphics.drawable.Drawable;
import android.util.DisplayMetrics;

public class Resources {
    public static class NotFoundException extends RuntimeException {
        public NotFoundException() {}

        public NotFoundException(String s) {
            super(s);
        }
    }

    private static final Resources SYSTEM = new Resources();

    private final DisplayMetrics metrics = new DisplayMetrics();

    public static Resources getSystem() {
        return SYSTEM;
    }

    public DisplayMetrics getDisplayMetrics() {
        DisplayMetrics m = metrics;
        m.density = m.scaledDensity = opti.Native.density();
        m.xdpi = m.ydpi = 160 * m.density;
        m.densityDpi = Math.round(m.xdpi);
        m.widthPixels = opti.Host.width;
        m.heightPixels = opti.Host.height;
        return m;
    }

    public Configuration getConfiguration() {
        DisplayMetrics m = getDisplayMetrics();
        Configuration c = new Configuration();
        c.screenWidthDp = (int) (m.widthPixels / m.density);
        c.screenHeightDp = (int) (m.heightPixels / m.density);
        c.densityDpi = m.densityDpi;
        return c;
    }

    private static NotFoundException missing(int id, String as) {
        return new NotFoundException("Resource ID #0x" + Integer.toHexString(id) + " as " + as);
    }

    private static String value(int id, String types, String as) {
        String v = opti.Native.resource(id);
        if (v == null || types.indexOf(v.charAt(0)) < 0) throw missing(id, as);
        return v.substring(2);
    }

    public String getString(int id) {
        return value(id, "sidfb", "string");
    }

    public String getString(int id, Object... args) {
        return String.format(getString(id), args);
    }

    public CharSequence getText(int id) {
        return getString(id);
    }

    public int getColor(int id) {
        return Integer.parseInt(value(id, "ci", "color"));
    }

    public int getInteger(int id) {
        return Integer.parseInt(value(id, "i", "integer"));
    }

    public boolean getBoolean(int id) {
        return value(id, "b", "bool").equals("1");
    }

    public float getDimension(int id) {
        return Float.parseFloat(value(id, "d", "dimension"));
    }

    public int getDimensionPixelSize(int id) {
        float v = getDimension(id);
        int n = Math.round(v);
        return n != 0 || v == 0 ? n : v > 0 ? 1 : -1;
    }

    public int getDimensionPixelOffset(int id) {
        return (int) getDimension(id);
    }

    public Drawable getDrawable(int id) {
        Drawable d = opti.Drawables.load(id);
        if (d == null) throw missing(id, "drawable");
        return d;
    }
}

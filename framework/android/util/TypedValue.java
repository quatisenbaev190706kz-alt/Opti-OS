package android.util;

public class TypedValue {
    public static final int COMPLEX_UNIT_PX = 0;
    public static final int COMPLEX_UNIT_DIP = 1;
    public static final int COMPLEX_UNIT_SP = 2;
    public static final int COMPLEX_UNIT_PT = 3;
    public static final int COMPLEX_UNIT_IN = 4;
    public static final int COMPLEX_UNIT_MM = 5;

    public static float applyDimension(int unit, float v, DisplayMetrics m) {
        switch (unit) {
            case COMPLEX_UNIT_PX: return v;
            case COMPLEX_UNIT_DIP: return v * m.density;
            case COMPLEX_UNIT_SP: return v * m.scaledDensity;
            case COMPLEX_UNIT_PT: return v * m.xdpi / 72;
            case COMPLEX_UNIT_IN: return v * m.xdpi;
            case COMPLEX_UNIT_MM: return v * m.xdpi / 25.4f;
        }
        return 0;
    }
}

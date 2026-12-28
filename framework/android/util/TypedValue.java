package android.util;

public class TypedValue {
    public static final int TYPE_NULL = 0, TYPE_REFERENCE = 1, TYPE_ATTRIBUTE = 2, TYPE_STRING = 3, TYPE_FLOAT = 4, TYPE_DIMENSION = 5, TYPE_FRACTION = 6;
    public static final int TYPE_FIRST_INT = 16, TYPE_INT_DEC = 16, TYPE_INT_HEX = 17, TYPE_INT_BOOLEAN = 18;
    public static final int TYPE_FIRST_COLOR_INT = 28, TYPE_INT_COLOR_ARGB8 = 28, TYPE_INT_COLOR_RGB8 = 29, TYPE_INT_COLOR_ARGB4 = 30, TYPE_INT_COLOR_RGB4 = 31;
    public static final int TYPE_LAST_COLOR_INT = 31, TYPE_LAST_INT = 31;
    public static final int COMPLEX_UNIT_SHIFT = 0, COMPLEX_UNIT_MASK = 15;
    public static final int COMPLEX_UNIT_PX = 0, COMPLEX_UNIT_DIP = 1, COMPLEX_UNIT_SP = 2, COMPLEX_UNIT_PT = 3, COMPLEX_UNIT_IN = 4, COMPLEX_UNIT_MM = 5;
    public static final int COMPLEX_UNIT_FRACTION = 0, COMPLEX_UNIT_FRACTION_PARENT = 1;
    public static final int COMPLEX_RADIX_SHIFT = 4, COMPLEX_RADIX_MASK = 3, COMPLEX_MANTISSA_SHIFT = 8, COMPLEX_MANTISSA_MASK = 0xffffff;
    public static final int DENSITY_DEFAULT = 0, DENSITY_NONE = 0xffff;
    public static final int DATA_NULL_UNDEFINED = 0, DATA_NULL_EMPTY = 1;

    private static final float[] RADIX = {1f / 256, 1f / 32768, 1f / 8388608, 1f / 2147483648f};

    public int type, data, resourceId, assetCookie, density, changingConfigurations;
    public CharSequence string;

    public final float getFloat() {
        return Float.intBitsToFloat(data);
    }

    /** Takes a value as opti.Native gives it. */
    public final void opti$set(String s) {
        string = null;
        density = data = assetCookie = 0;
        resourceId = opti.Attrs.source(s);
        String b = opti.Attrs.body(s);
        switch (s.charAt(0)) {
            case 's':
                type = TYPE_STRING;
                string = b;
                break;
            case 'd':
                type = TYPE_DIMENSION;
                data = pack(Float.parseFloat(b));
                break;
            case 'f':
                type = TYPE_FLOAT;
                data = Float.floatToRawIntBits(Float.parseFloat(b));
                break;
            case 'p': {
                float f = Float.parseFloat(b);
                type = TYPE_FRACTION;
                data = f > 500 ? pack(f - 1000) | COMPLEX_UNIT_FRACTION_PARENT : pack(f);
                break;
            }
            case 'r': {
                String file = opti.Native.file(resourceId);
                type = file == null ? TYPE_REFERENCE : TYPE_STRING;
                string = file;
                data = resourceId;
                break;
            }
            case 'a':
                type = TYPE_ATTRIBUTE;
                data = Integer.parseInt(b);
                break;
            default:
                type = s.charAt(0) == 'b' ? TYPE_INT_BOOLEAN : s.charAt(0) == 'c' ? TYPE_INT_COLOR_ARGB8 : TYPE_INT_DEC;
                data = Integer.parseInt(b);
        }
    }

    /** A number of pixels in the packed form of resources. */
    private static int pack(float v) {
        for (int r = 3; r >= 0; r--) {
            float m = v / RADIX[r] / 256;
            if (Math.abs(m) < 0x7fffff || r == 0) return Math.round(m) << 8 | r << COMPLEX_RADIX_SHIFT;
        }
        return 0;
    }

    public static float complexToFloat(int d) {
        return (d & 0xffffff00) * RADIX[d >> COMPLEX_RADIX_SHIFT & COMPLEX_RADIX_MASK];
    }

    public static float complexToDimension(int d, DisplayMetrics m) {
        return applyDimension(d & COMPLEX_UNIT_MASK, complexToFloat(d), m);
    }

    public static int complexToDimensionPixelOffset(int d, DisplayMetrics m) {
        return (int) complexToDimension(d, m);
    }

    public static int complexToDimensionPixelSize(int d, DisplayMetrics m) {
        float v = complexToDimension(d, m);
        int n = Math.round(v);
        return n != 0 || v == 0 ? n : v > 0 ? 1 : -1;
    }

    public static float complexToFraction(int d, float base, float parent) {
        return complexToFloat(d) * ((d & COMPLEX_UNIT_MASK) == COMPLEX_UNIT_FRACTION_PARENT ? parent : base);
    }

    public int getComplexUnit() {
        return data & COMPLEX_UNIT_MASK;
    }

    public float getDimension(DisplayMetrics m) {
        return complexToDimension(data, m);
    }

    public float getFraction(float base, float parent) {
        return complexToFraction(data, base, parent);
    }

    public final CharSequence coerceToString() {
        return type == TYPE_STRING ? string : coerceToString(type, data);
    }

    public static final String coerceToString(int type, int data) {
        switch (type) {
            case TYPE_NULL: return null;
            case TYPE_REFERENCE: return "@" + data;
            case TYPE_ATTRIBUTE: return "?" + data;
            case TYPE_FLOAT: return Float.toString(Float.intBitsToFloat(data));
            case TYPE_DIMENSION: return complexToFloat(data) + "px";
            case TYPE_FRACTION: return complexToFloat(data) * 100 + "%";
            case TYPE_INT_HEX: return "0x" + Integer.toHexString(data);
            case TYPE_INT_BOOLEAN: return data != 0 ? "true" : "false";
        }
        if (type >= TYPE_FIRST_COLOR_INT && type <= TYPE_LAST_COLOR_INT) return "#" + Integer.toHexString(data);
        return type >= TYPE_FIRST_INT && type <= TYPE_LAST_INT ? Integer.toString(data) : null;
    }

    public void setTo(TypedValue o) {
        type = o.type;
        data = o.data;
        string = o.string;
        resourceId = o.resourceId;
        density = o.density;
        assetCookie = o.assetCookie;
    }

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

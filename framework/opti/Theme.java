package opti;

/** The look of the standard widgets. Light, as apps without a night theme expect. */
public final class Theme {
    public static final int BACKGROUND = 0xfffafafa;
    public static final int CARD = 0xffffffff;
    public static final int TEXT = 0xff1b1f20;
    public static final int FAINT = 0xff6a7476;
    public static final int ACCENT = 0xff0e5a66;
    public static final int ON_ACCENT = 0xffffffff;
    public static final int BUTTON = 0xffdde7e8;
    public static final int LINE = 0xffc9d2d3;
    public static final int PRESS = 0x1f000000;

    private Theme() {}

    public static float dp(float v) {
        return v * Native.density();
    }

    public static int px(float v) {
        return Math.round(dp(v));
    }
}

package android.graphics;

public class Color {
    public static final int BLACK = 0xff000000;
    public static final int DKGRAY = 0xff444444;
    public static final int GRAY = 0xff888888;
    public static final int LTGRAY = 0xffcccccc;
    public static final int WHITE = 0xffffffff;
    public static final int RED = 0xffff0000;
    public static final int GREEN = 0xff00ff00;
    public static final int BLUE = 0xff0000ff;
    public static final int YELLOW = 0xffffff00;
    public static final int CYAN = 0xff00ffff;
    public static final int MAGENTA = 0xffff00ff;
    public static final int TRANSPARENT = 0;

    public static int alpha(int c) {
        return c >>> 24;
    }

    public static int red(int c) {
        return c >> 16 & 0xff;
    }

    public static int green(int c) {
        return c >> 8 & 0xff;
    }

    public static int blue(int c) {
        return c & 0xff;
    }

    public static int rgb(int r, int g, int b) {
        return 0xff000000 | r << 16 | g << 8 | b;
    }

    public static int argb(int a, int r, int g, int b) {
        return a << 24 | r << 16 | g << 8 | b;
    }

    public static int parseColor(String s) {
        if (s.length() > 1 && s.charAt(0) == '#') {
            long v = Long.parseLong(s.substring(1), 16);
            if (s.length() == 7) return (int) (v | 0xff000000L);
            if (s.length() == 9) return (int) v;
        }
        switch (s.toLowerCase()) {
            case "black": return BLACK;
            case "darkgray": return DKGRAY;
            case "gray": return GRAY;
            case "lightgray": return LTGRAY;
            case "white": return WHITE;
            case "red": return RED;
            case "green": return GREEN;
            case "blue": return BLUE;
            case "yellow": return YELLOW;
            case "cyan": return CYAN;
            case "magenta": return MAGENTA;
        }
        throw new IllegalArgumentException("Unknown color");
    }

    public static int HSVToColor(float[] hsv) {
        return HSVToColor(255, hsv);
    }

    public static int HSVToColor(int a, float[] hsv) {
        float h = (hsv[0] % 360 + 360) % 360 / 60, s = Math.max(0, Math.min(1, hsv[1])), v = Math.max(0, Math.min(1, hsv[2]));
        float c = v * s, x = c * (1 - Math.abs(h % 2 - 1)), m = v - c, r, g, b;
        if (h < 1) { r = c; g = x; b = 0; }
        else if (h < 2) { r = x; g = c; b = 0; }
        else if (h < 3) { r = 0; g = c; b = x; }
        else if (h < 4) { r = 0; g = x; b = c; }
        else if (h < 5) { r = x; g = 0; b = c; }
        else { r = c; g = 0; b = x; }
        return argb(a, Math.round((r + m) * 255), Math.round((g + m) * 255), Math.round((b + m) * 255));
    }

    public static void colorToHSV(int c, float[] hsv) {
        float r = red(c) / 255f, g = green(c) / 255f, b = blue(c) / 255f;
        float max = Math.max(r, Math.max(g, b)), d = max - Math.min(r, Math.min(g, b)), h = 0;
        if (d > 0) h = max == r ? (g - b) / d : max == g ? (b - r) / d + 2 : (r - g) / d + 4;
        hsv[0] = (h * 60 + 360) % 360;
        hsv[1] = max == 0 ? 0 : d / max;
        hsv[2] = max;
    }
}

package android.content.res;

/** Only one colour per list so far. */
public class ColorStateList {
    private final int color;

    public ColorStateList(int[][] states, int[] colors) {
        color = colors.length == 0 ? 0 : colors[colors.length - 1];
    }

    public static ColorStateList valueOf(int c) {
        return new ColorStateList(new int[][] {{}}, new int[] {c});
    }

    public int getDefaultColor() {
        return color;
    }
}

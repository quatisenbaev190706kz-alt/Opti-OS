package android.content.res;

import android.util.StateSet;

public class ColorStateList implements android.os.Parcelable {
    private static final int[][] ANY = {{}};

    private final int[][] states;
    private final int[] colors;

    public ColorStateList(int[][] states, int[] colors) {
        this.states = states;
        this.colors = colors;
    }

    public static ColorStateList valueOf(int c) {
        return new ColorStateList(ANY, new int[] {c});
    }

    public int getColorForState(int[] state, int other) {
        for (int i = 0; i < states.length; i++) if (StateSet.stateSetMatches(states[i], state)) return colors[i];
        return other;
    }

    /** The colour for no state in particular: the last one that asks for nothing, else the first. */
    public int getDefaultColor() {
        for (int i = states.length - 1; i >= 0; i--) if (states[i].length == 0) return colors[i];
        return colors.length == 0 ? 0xffff0000 : colors[0];
    }

    public ColorStateList withAlpha(int a) {
        int[] c = new int[colors.length];
        for (int i = 0; i < c.length; i++) c[i] = colors[i] & 0xffffff | a << 24;
        return new ColorStateList(states, c);
    }

    public boolean isStateful() {
        return states.length > 1 || states.length == 1 && states[0].length > 0;
    }

    public boolean isOpaque() {
        for (int c : colors) if (c >>> 24 != 255) return false;
        return true;
    }

    public int[] getColors() {
        return colors;
    }

    public int[][] getStates() {
        return states;
    }

    public String toString() {
        return "ColorStateList{" + java.util.Arrays.toString(colors) + "}";
    }
}

package android.util;

public class StateSet {
    public static final int[] WILD_CARD = {}, NOTHING = {0};

    private StateSet() {}

    public static boolean isWildCard(int[] want) {
        return want.length == 0 || want[0] == 0;
    }

    /** Whether every state asked for is there, and none of those given as negative. */
    public static boolean stateSetMatches(int[] want, int[] state) {
        for (int w : want) {
            if (w == 0) return true;
            boolean has = false;
            for (int s : state) has |= s != 0 && s == Math.abs(w);
            if (has != w > 0) return false;
        }
        return true;
    }

    public static boolean stateSetMatches(int[] want, int state) {
        return stateSetMatches(want, new int[] {state});
    }

    public static int[] trimStateSet(int[] v, int n) {
        return v.length == n ? v : java.util.Arrays.copyOf(v, n);
    }
}

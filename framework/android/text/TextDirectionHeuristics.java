package android.text;

public class TextDirectionHeuristics {
    private static final TextDirectionHeuristic LEFT = new TextDirectionHeuristic() {
        public boolean isRtl(char[] s, int from, int count) {
            return false;
        }

        public boolean isRtl(CharSequence s, int from, int count) {
            return false;
        }
    };

    public static final TextDirectionHeuristic LTR = LEFT, RTL = LEFT, FIRSTSTRONG_LTR = LEFT, FIRSTSTRONG_RTL = LEFT, ANYRTL_LTR = LEFT, LOCALE = LEFT;
}

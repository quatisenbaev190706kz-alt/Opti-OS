package android.text;

public interface TextDirectionHeuristic {
    boolean isRtl(char[] s, int from, int count);
    boolean isRtl(CharSequence s, int from, int count);
}

package android.text;

public interface GetChars extends CharSequence {
    void getChars(int from, int to, char[] out, int at);
}

package android.text;

public interface Editable extends CharSequence {
    Editable replace(int from, int to, CharSequence s);
    Editable insert(int at, CharSequence s);
    Editable delete(int from, int to);
    Editable append(CharSequence s);
    Editable append(char c);
    void clear();
}

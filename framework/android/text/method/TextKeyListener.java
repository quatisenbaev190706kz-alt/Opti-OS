package android.text.method;

import android.text.Editable;
import android.text.InputType;

public class TextKeyListener extends BaseKeyListener {
    public enum Capitalize { NONE, SENTENCES, WORDS, CHARACTERS }

    private final Capitalize caps;
    private final boolean auto;

    public TextKeyListener(Capitalize c, boolean auto) {
        caps = c;
        this.auto = auto;
    }

    public static TextKeyListener getInstance(boolean auto, Capitalize c) {
        return new TextKeyListener(c, auto);
    }

    public static TextKeyListener getInstance() {
        return getInstance(false, Capitalize.NONE);
    }

    public static boolean shouldCap(Capitalize c, CharSequence s, int at) {
        if (c == Capitalize.NONE) return false;
        if (c == Capitalize.CHARACTERS || at == 0) return true;
        int i = at;
        while (i > 0 && s.charAt(i - 1) == ' ') i--;
        return i < at && (c == Capitalize.WORDS || i > 0 && ".!?".indexOf(s.charAt(i - 1)) >= 0);
    }

    public static void clear(Editable e) {
        e.clear();
    }

    public int getInputType() {
        int f = caps == Capitalize.CHARACTERS ? InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS : caps == Capitalize.WORDS ? InputType.TYPE_TEXT_FLAG_CAP_WORDS : caps == Capitalize.SENTENCES ? InputType.TYPE_TEXT_FLAG_CAP_SENTENCES : 0;
        return InputType.TYPE_CLASS_TEXT | f | (auto ? InputType.TYPE_TEXT_FLAG_AUTO_CORRECT : 0);
    }

    public void release() {}
}

package android.text.method;

import android.text.InputFilter;
import android.text.Spanned;

public abstract class NumberKeyListener extends BaseKeyListener implements InputFilter {
    protected abstract char[] getAcceptedChars();

    public CharSequence filter(CharSequence s, int start, int end, Spanned into, int from, int to) {
        String ok = new String(getAcceptedChars());
        StringBuilder b = new StringBuilder();
        for (int i = start; i < end; i++) if (ok.indexOf(s.charAt(i)) >= 0) b.append(s.charAt(i));
        return b.length() == end - start ? null : b.toString();
    }
}

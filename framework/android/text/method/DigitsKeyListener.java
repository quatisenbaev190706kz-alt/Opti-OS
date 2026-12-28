package android.text.method;

import android.text.InputType;
import android.text.Spanned;

public class DigitsKeyListener extends NumberKeyListener {
    private final String accepted;
    private final boolean sign, decimal;

    public DigitsKeyListener() {
        this(false, false);
    }

    public DigitsKeyListener(boolean sign, boolean decimal) {
        this("0123456789" + (sign ? "-+" : "") + (decimal ? "." : ""), sign, decimal);
    }

    private DigitsKeyListener(String s, boolean sign, boolean decimal) {
        accepted = s;
        this.sign = sign;
        this.decimal = decimal;
    }

    public static DigitsKeyListener getInstance() {
        return new DigitsKeyListener();
    }

    public static DigitsKeyListener getInstance(boolean sign, boolean decimal) {
        return new DigitsKeyListener(sign, decimal);
    }

    public static DigitsKeyListener getInstance(String accepted) {
        return new DigitsKeyListener(accepted, false, false);
    }

    protected char[] getAcceptedChars() {
        return accepted.toCharArray();
    }

    public int getInputType() {
        return InputType.TYPE_CLASS_NUMBER | (sign ? InputType.TYPE_NUMBER_FLAG_SIGNED : 0) | (decimal ? InputType.TYPE_NUMBER_FLAG_DECIMAL : 0);
    }

    /** One sign at the front, one point. */
    public CharSequence filter(CharSequence s, int start, int end, Spanned into, int from, int to) {
        CharSequence r = super.filter(s, start, end, into, from, to);
        if (!sign && !decimal) return r;
        String t = (r == null ? s.subSequence(start, end) : r).toString();
        StringBuilder b = new StringBuilder();
        String rest = into.subSequence(0, from).toString() + into.subSequence(to, into.length());
        boolean point = rest.indexOf('.') >= 0, signed = rest.startsWith("-") || rest.startsWith("+");
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c == '.' && point || (c == '-' || c == '+') && (signed || from + b.length() > 0)) continue;
            point |= c == '.';
            b.append(c);
        }
        return b.length() == end - start ? null : b.toString();
    }
}

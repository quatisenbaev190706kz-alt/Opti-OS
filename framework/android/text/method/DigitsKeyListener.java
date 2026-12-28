package android.text.method;

public class DigitsKeyListener extends NumberKeyListener {
    private final String accepted;

    public DigitsKeyListener() {
        this(false, false);
    }

    public DigitsKeyListener(boolean sign, boolean decimal) {
        this("0123456789" + (sign ? "-+" : "") + (decimal ? "." : ""));
    }

    private DigitsKeyListener(String s) {
        accepted = s;
    }

    public static DigitsKeyListener getInstance() {
        return new DigitsKeyListener();
    }

    public static DigitsKeyListener getInstance(boolean sign, boolean decimal) {
        return new DigitsKeyListener(sign, decimal);
    }

    public static DigitsKeyListener getInstance(String accepted) {
        return new DigitsKeyListener(accepted);
    }

    protected char[] getAcceptedChars() {
        return accepted.toCharArray();
    }

    public int getInputType() {
        return 2;
    }
}

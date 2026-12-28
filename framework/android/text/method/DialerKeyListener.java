package android.text.method;

public class DialerKeyListener extends NumberKeyListener {
    public static final char[] CHARACTERS = "0123456789#*+-(),/N. ;".toCharArray();
    private static final DialerKeyListener INSTANCE = new DialerKeyListener();

    public static DialerKeyListener getInstance() {
        return INSTANCE;
    }

    protected char[] getAcceptedChars() {
        return CHARACTERS;
    }

    public int getInputType() {
        return android.text.InputType.TYPE_CLASS_PHONE;
    }
}

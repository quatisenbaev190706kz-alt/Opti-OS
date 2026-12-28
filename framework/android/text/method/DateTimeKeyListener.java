package android.text.method;

public class DateTimeKeyListener extends NumberKeyListener {
    public static final char[] CHARACTERS = "0123456789amp:/- ".toCharArray();
    private static final DateTimeKeyListener INSTANCE = new DateTimeKeyListener();

    public static DateTimeKeyListener getInstance() {
        return INSTANCE;
    }

    protected char[] getAcceptedChars() {
        return CHARACTERS;
    }

    public int getInputType() {
        return android.text.InputType.TYPE_CLASS_DATETIME;
    }
}

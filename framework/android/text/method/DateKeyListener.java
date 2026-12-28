package android.text.method;

public class DateKeyListener extends NumberKeyListener {
    public static final char[] CHARACTERS = "0123456789/-.".toCharArray();
    private static final DateKeyListener INSTANCE = new DateKeyListener();

    public static DateKeyListener getInstance() {
        return INSTANCE;
    }

    protected char[] getAcceptedChars() {
        return CHARACTERS;
    }

    public int getInputType() {
        return android.text.InputType.TYPE_CLASS_DATETIME | android.text.InputType.TYPE_DATETIME_VARIATION_DATE;
    }
}

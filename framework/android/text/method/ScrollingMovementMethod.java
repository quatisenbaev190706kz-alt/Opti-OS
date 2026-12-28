package android.text.method;

public class ScrollingMovementMethod extends BaseMovementMethod {
    private static final MovementMethod INSTANCE = new ScrollingMovementMethod();

    public static MovementMethod getInstance() {
        return INSTANCE;
    }
}

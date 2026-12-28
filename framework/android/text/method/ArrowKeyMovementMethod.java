package android.text.method;

public class ArrowKeyMovementMethod extends BaseMovementMethod {
    private static final MovementMethod INSTANCE = new ArrowKeyMovementMethod();

    public static MovementMethod getInstance() {
        return INSTANCE;
    }

    public boolean canSelectArbitrarily() {
        return true;
    }
}

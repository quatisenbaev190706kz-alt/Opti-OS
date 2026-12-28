package android.text.method;

public class HideReturnsTransformationMethod extends ReplacementTransformationMethod {
    private static final HideReturnsTransformationMethod INSTANCE = new HideReturnsTransformationMethod();

    public static HideReturnsTransformationMethod getInstance() {
        return INSTANCE;
    }

    protected char[] getOriginal() {
        return new char[] {'\r'};
    }

    protected char[] getReplacement() {
        return new char[] {'\ufeff'};
    }
}

package android.text.method;

public class SingleLineTransformationMethod extends ReplacementTransformationMethod {
    private static final SingleLineTransformationMethod INSTANCE = new SingleLineTransformationMethod();

    public static SingleLineTransformationMethod getInstance() {
        return INSTANCE;
    }

    protected char[] getOriginal() {
        return new char[] {'\n', '\r'};
    }

    protected char[] getReplacement() {
        return new char[] {' ', '\ufeff'};
    }
}

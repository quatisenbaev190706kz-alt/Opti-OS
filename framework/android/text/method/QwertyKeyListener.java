package android.text.method;

public class QwertyKeyListener extends BaseKeyListener {
    private final TextKeyListener.Capitalize caps;
    private final boolean auto;

    public QwertyKeyListener(TextKeyListener.Capitalize c, boolean auto) {
        caps = c;
        this.auto = auto;
    }

    public static QwertyKeyListener getInstance(boolean auto, TextKeyListener.Capitalize c) {
        return new QwertyKeyListener(c, auto);
    }

    public int getInputType() {
        return new TextKeyListener(caps, auto).getInputType();
    }
}

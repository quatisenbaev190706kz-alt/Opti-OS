package android.content;

public class MutableContextWrapper extends ContextWrapper {
    private Context now;

    public MutableContextWrapper(Context c) {
        super(c);
        now = c;
    }

    public void setBaseContext(Context c) {
        opti$base(now = c);
    }
}

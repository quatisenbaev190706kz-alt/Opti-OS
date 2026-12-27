package android.app;

import android.content.Context;
import android.content.ContextWrapper;

public class Application extends ContextWrapper {
    public Application() {
        super(null);
    }

    public void onCreate() {}

    /** For opti.Host. */
    public final void opti$attach(Context c) {
        attachBaseContext(c);
    }
}

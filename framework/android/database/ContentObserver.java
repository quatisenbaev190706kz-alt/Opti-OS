package android.database;

import android.net.Uri;
import android.os.Handler;

public abstract class ContentObserver {
    private final Handler handler;

    public ContentObserver(Handler h) {
        handler = h;
    }

    public boolean deliverSelfNotifications() {
        return false;
    }

    public void onChange(boolean self) {}

    public void onChange(boolean self, Uri u) {
        onChange(self);
    }

    public final void dispatchChange(boolean self) {
        dispatchChange(self, null);
    }

    public final void dispatchChange(final boolean self, final Uri u) {
        if (handler == null) {
            onChange(self, u);
            return;
        }
        handler.post(new Runnable() {
            public void run() {
                onChange(self, u);
            }
        });
    }
}

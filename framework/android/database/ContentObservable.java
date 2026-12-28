package android.database;

import android.net.Uri;

public class ContentObservable extends Observable<ContentObserver> {
    public void dispatchChange(boolean self) {
        dispatchChange(self, null);
    }

    public void dispatchChange(boolean self, Uri u) {
        for (ContentObserver o : mObservers.toArray(new ContentObserver[0])) if (!self || o.deliverSelfNotifications()) o.dispatchChange(self, u);
    }

    public void notifyChange(boolean self) {
        for (ContentObserver o : mObservers.toArray(new ContentObserver[0])) o.onChange(self, null);
    }
}

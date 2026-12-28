package android.database;

import java.util.ArrayList;

public abstract class Observable<T> {
    protected final ArrayList<T> mObservers = new ArrayList<T>();

    public void registerObserver(T o) {
        if (o == null) throw new IllegalArgumentException("The observer is null.");
        if (mObservers.contains(o)) throw new IllegalStateException("Observer " + o + " is already registered.");
        mObservers.add(o);
    }

    public void unregisterObserver(T o) {
        if (o == null) throw new IllegalArgumentException("The observer is null.");
        if (!mObservers.remove(o)) throw new IllegalStateException("Observer " + o + " was not registered.");
    }

    public void unregisterAll() {
        mObservers.clear();
    }
}

package android.database;

public class DataSetObservable extends Observable<DataSetObserver> {
    // Backwards: an observer may leave while it is told.

    public void notifyChanged() {
        for (int i = mObservers.size() - 1; i >= 0; i--) if (i < mObservers.size()) mObservers.get(i).onChanged();
    }

    public void notifyInvalidated() {
        for (int i = mObservers.size() - 1; i >= 0; i--) if (i < mObservers.size()) mObservers.get(i).onInvalidated();
    }
}

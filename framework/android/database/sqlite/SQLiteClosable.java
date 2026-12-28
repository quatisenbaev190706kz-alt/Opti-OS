package android.database.sqlite;

import java.io.Closeable;

public abstract class SQLiteClosable implements Closeable {
    private int users = 1;

    protected abstract void onAllReferencesReleased();

    @Deprecated
    protected void onAllReferencesReleasedFromContainer() {
        onAllReferencesReleased();
    }

    public void acquireReference() {
        if (users <= 0) throw new IllegalStateException("attempt to re-open an already-closed object: " + this);
        users++;
    }

    public void releaseReference() {
        if (--users == 0) onAllReferencesReleased();
    }

    @Deprecated
    public void releaseReferenceFromContainer() {
        if (--users == 0) onAllReferencesReleasedFromContainer();
    }

    public void close() {
        if (users > 0) releaseReference();
    }
}

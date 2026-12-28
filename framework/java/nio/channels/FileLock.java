package java.nio.channels;

/** Only one process has the files of an app. */
public class FileLock implements AutoCloseable {
    private boolean valid = true;

    public final boolean isValid() {
        return valid;
    }

    public final boolean isShared() {
        return false;
    }

    public void release() {
        valid = false;
    }

    public final void close() {
        release();
    }
}

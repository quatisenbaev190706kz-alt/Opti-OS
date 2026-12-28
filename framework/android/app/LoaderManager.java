package android.app;

import android.content.Loader;
import android.os.Bundle;

public abstract class LoaderManager {
    public interface LoaderCallbacks<D> {
        Loader<D> onCreateLoader(int id, Bundle args);
        void onLoadFinished(Loader<D> l, D data);
        void onLoaderReset(Loader<D> l);
    }

    public abstract <D> Loader<D> initLoader(int id, Bundle args, LoaderCallbacks<D> c);
    public abstract <D> Loader<D> restartLoader(int id, Bundle args, LoaderCallbacks<D> c);
    public abstract void destroyLoader(int id);
    public abstract <D> Loader<D> getLoader(int id);
    public static void enableDebugLogging(boolean on) {}
}

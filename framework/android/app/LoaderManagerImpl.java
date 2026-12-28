package android.app;

import android.content.Loader;
import android.os.Bundle;
import android.util.SparseArray;

@SuppressWarnings("unchecked")
final class LoaderManagerImpl extends LoaderManager {
    private final class One implements Loader.OnLoadCompleteListener<Object> {
        final int id;
        LoaderCallbacks<Object> callbacks;
        Loader<Object> loader;
        Object data;
        boolean has, told;

        One(int id) {
            this.id = id;
        }

        public void onLoadComplete(Loader<Object> l, Object d) {
            if (all.get(id) != this) return;
            data = d;
            has = true;
            tell();
        }

        void tell() {
            told = true;
            callbacks.onLoadFinished(loader, data);
        }

        void end() {
            if (told) callbacks.onLoaderReset(loader);
            loader.unregisterListener(this);
            loader.reset();
        }
    }

    private final SparseArray<One> all = new SparseArray<One>();
    private boolean started;

    LoaderManagerImpl(boolean started) {
        this.started = started;
    }

    public <D> Loader<D> initLoader(int id, Bundle args, LoaderCallbacks<D> c) {
        One o = all.get(id);
        if (o == null) return make(id, args, c);
        o.callbacks = (LoaderCallbacks<Object>) c;
        if (o.has && started) o.tell();
        return (Loader<D>) o.loader;
    }

    private <D> Loader<D> make(int id, Bundle args, LoaderCallbacks<D> c) {
        One o = new One(id);
        o.callbacks = (LoaderCallbacks<Object>) c;
        o.loader = o.callbacks.onCreateLoader(id, args);
        if (o.loader == null) throw new IllegalArgumentException("Object returned from onCreateLoader must not be null");
        all.put(id, o);
        o.loader.registerListener(id, o);
        if (started) o.loader.startLoading();
        return (Loader<D>) o.loader;
    }

    public <D> Loader<D> restartLoader(int id, Bundle args, LoaderCallbacks<D> c) {
        One o = all.get(id);
        Loader<D> l = make(id, args, c);
        if (o != null) {
            o.loader.unregisterListener(o);
            o.loader.reset();
        }
        return l;
    }

    public void destroyLoader(int id) {
        One o = all.get(id);
        if (o == null) return;
        all.remove(id);
        o.end();
    }

    public <D> Loader<D> getLoader(int id) {
        One o = all.get(id);
        return o == null ? null : (Loader<D>) o.loader;
    }

    void start() {
        if (started) return;
        started = true;
        for (int i = 0; i < all.size(); i++) {
            One o = all.valueAt(i);
            o.loader.startLoading();
            if (o.has && !o.told) o.tell();
        }
    }

    void stop() {
        started = false;
        for (int i = 0; i < all.size(); i++) all.valueAt(i).loader.stopLoading();
    }

    void destroy() {
        while (all.size() > 0) destroyLoader(all.keyAt(0));
    }
}

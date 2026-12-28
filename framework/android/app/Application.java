package android.app;

import android.content.ComponentCallbacks;
import android.content.ComponentCallbacks2;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.Configuration;
import android.os.Bundle;
import java.util.ArrayList;

public class Application extends ContextWrapper implements ComponentCallbacks2 {
    public interface ActivityLifecycleCallbacks {
        void onActivityCreated(Activity a, Bundle saved);
        void onActivityStarted(Activity a);
        void onActivityResumed(Activity a);
        void onActivityPaused(Activity a);
        void onActivityStopped(Activity a);
        void onActivitySaveInstanceState(Activity a, Bundle out);
        void onActivityDestroyed(Activity a);
    }

    public interface OnProvideAssistDataListener {
        void onProvideAssistData(Activity a, Bundle b);
    }

    public final ArrayList<ComponentCallbacks> opti$callbacks = new ArrayList<ComponentCallbacks>();
    private final ArrayList<ActivityLifecycleCallbacks> watchers = new ArrayList<ActivityLifecycleCallbacks>();

    public Application() {
        super(null);
    }

    /** For opti.Host. */
    public final void opti$attach(Context c) {
        attachBaseContext(c);
    }

    /** 0 created, 1 started, 2 resumed, 3 paused, 4 stopped, 5 saves, 6 destroyed */
    final void opti$tell(int what, Activity a, Bundle b) {
        for (ActivityLifecycleCallbacks c : new ArrayList<ActivityLifecycleCallbacks>(watchers)) {
            switch (what) {
                case 0: c.onActivityCreated(a, b); break;
                case 1: c.onActivityStarted(a); break;
                case 2: c.onActivityResumed(a); break;
                case 3: c.onActivityPaused(a); break;
                case 4: c.onActivityStopped(a); break;
                case 5: c.onActivitySaveInstanceState(a, b); break;
                case 6: c.onActivityDestroyed(a); break;
            }
        }
    }

    public void registerActivityLifecycleCallbacks(ActivityLifecycleCallbacks c) {
        watchers.add(c);
    }

    public void unregisterActivityLifecycleCallbacks(ActivityLifecycleCallbacks c) {
        watchers.remove(c);
    }

    public void registerOnProvideAssistDataListener(OnProvideAssistDataListener l) {}
    public void unregisterOnProvideAssistDataListener(OnProvideAssistDataListener l) {}

    public static String getProcessName() {
        return opti.Native.packageName();
    }

    public void onCreate() {}
    public void onTerminate() {}

    public void onConfigurationChanged(Configuration n) {
        for (ComponentCallbacks c : new ArrayList<ComponentCallbacks>(opti$callbacks)) c.onConfigurationChanged(n);
    }

    public void onLowMemory() {
        for (ComponentCallbacks c : new ArrayList<ComponentCallbacks>(opti$callbacks)) c.onLowMemory();
    }

    public void onTrimMemory(int level) {
        for (ComponentCallbacks c : new ArrayList<ComponentCallbacks>(opti$callbacks)) if (c instanceof ComponentCallbacks2) ((ComponentCallbacks2) c).onTrimMemory(level);
    }
}

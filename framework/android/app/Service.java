package android.app;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.IBinder;

public abstract class Service extends ContextWrapper implements android.content.ComponentCallbacks2 {
    public static final int START_STICKY_COMPATIBILITY = 0, START_STICKY = 1, START_NOT_STICKY = 2, START_REDELIVER_INTENT = 3, START_FLAG_REDELIVERY = 1, START_FLAG_RETRY = 2;
    public static final int STOP_FOREGROUND_REMOVE = 1, STOP_FOREGROUND_DETACH = 2;

    private Application app;

    public Service() {
        super(null);
    }

    public final void opti$attach(Context c, Application a) {
        attachBaseContext(c);
        app = a;
    }

    public final Application getApplication() {
        return app;
    }

    public void onCreate() {}

    @Deprecated
    public void onStart(Intent i, int id) {}

    public int onStartCommand(Intent i, int flags, int id) {
        onStart(i, id);
        return START_STICKY;
    }

    public void onDestroy() {}
    public void onConfigurationChanged(Configuration c) {}
    public void onLowMemory() {}
    public void onTrimMemory(int level) {}
    public void onTaskRemoved(Intent i) {}

    public abstract IBinder onBind(Intent i);

    public boolean onUnbind(Intent i) {
        return false;
    }

    public void onRebind(Intent i) {}

    public final void stopSelf() {
        stopSelf(-1);
    }

    public final void stopSelf(int id) {
        stopSelfResult(id);
    }

    public final boolean stopSelfResult(int id) {
        return opti.Parts.stopSelf(this, id);
    }

    private int shown;

    public final void startForeground(int id, Notification n) {
        shown = id;
        NotificationManager.opti$get().notify(id, n);
    }

    public final void startForeground(int id, Notification n, int type) {
        startForeground(id, n);
    }

    public final void stopForeground(boolean remove) {
        if (remove && shown != 0) NotificationManager.opti$get().cancel(shown);
        shown = 0;
    }

    public final void stopForeground(int how) {
        stopForeground(how == STOP_FOREGROUND_REMOVE);
    }

    protected void dump(java.io.FileDescriptor f, java.io.PrintWriter w, String[] args) {}
}

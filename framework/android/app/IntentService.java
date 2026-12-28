package android.app;

import android.content.Intent;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;

/** Does one job after another on a thread of its own, then ends. */
public abstract class IntentService extends Service {
    private final String name;
    private HandlerThread thread;
    private Handler jobs;
    private boolean again;

    public IntentService(String name) {
        this.name = name;
    }

    public void setIntentRedelivery(boolean on) {
        again = on;
    }

    public void onCreate() {
        super.onCreate();
        thread = new HandlerThread("IntentService[" + name + "]");
        thread.start();
        jobs = new Handler(thread.getLooper());
    }

    public void onStart(final Intent i, final int id) {
        jobs.post(new Runnable() {
            public void run() {
                onHandleIntent(i);
                stopSelf(id);
            }
        });
    }

    public int onStartCommand(Intent i, int flags, int id) {
        onStart(i, id);
        return again ? START_REDELIVER_INTENT : START_NOT_STICKY;
    }

    public void onDestroy() {
        thread.quit();
    }

    public IBinder onBind(Intent i) {
        return null;
    }

    protected abstract void onHandleIntent(Intent i);
}

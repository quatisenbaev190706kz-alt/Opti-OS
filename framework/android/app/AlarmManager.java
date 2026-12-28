package android.app;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.util.HashMap;

/** Alarms go off while the app runs; it is not started for them. */
public class AlarmManager {
    public static final int RTC_WAKEUP = 0, RTC = 1, ELAPSED_REALTIME_WAKEUP = 2, ELAPSED_REALTIME = 3;
    public static final long INTERVAL_FIFTEEN_MINUTES = 900000, INTERVAL_HALF_HOUR = 1800000, INTERVAL_HOUR = 3600000, INTERVAL_HALF_DAY = 43200000, INTERVAL_DAY = 86400000, WINDOW_EXACT = 0;

    public interface OnAlarmListener {
        void onAlarm();
    }

    public static final class AlarmClockInfo {
        private final long time;
        private final PendingIntent show;

        public AlarmClockInfo(long time, PendingIntent show) {
            this.time = time;
            this.show = show;
        }

        public long getTriggerTime() {
            return time;
        }

        public PendingIntent getShowIntent() {
            return show;
        }
    }

    private static final Handler handler = new Handler(Looper.getMainLooper());
    private static final HashMap<Object, Runnable> set = new HashMap<Object, Runnable>();

    private static void at(int type, long when, final long every, final Object what, Handler on) {
        drop(what);
        final Handler h = on == null ? handler : on;
        long now = type >= ELAPSED_REALTIME_WAKEUP ? SystemClock.elapsedRealtime() : System.currentTimeMillis();
        Runnable r = new Runnable() {
            public void run() {
                if (every > 0) h.postDelayed(this, every);
                else set.remove(what);
                if (what instanceof OnAlarmListener) {
                    ((OnAlarmListener) what).onAlarm();
                    return;
                }
                try {
                    ((PendingIntent) what).send();
                } catch (PendingIntent.CanceledException e) {
                    drop(what);
                }
            }
        };
        set.put(what, r);
        h.postDelayed(r, when - now);
    }

    private static void drop(Object what) {
        Runnable r = set.remove(what);
        if (r != null) handler.removeCallbacks(r);
    }

    public void set(int type, long when, PendingIntent p) {
        at(type, when, 0, p, null);
    }

    public void set(int type, long when, String tag, OnAlarmListener l, Handler h) {
        at(type, when, 0, l, h);
    }

    public void setExact(int type, long when, PendingIntent p) {
        set(type, when, p);
    }

    public void setExact(int type, long when, String tag, OnAlarmListener l, Handler h) {
        set(type, when, tag, l, h);
    }

    public void setWindow(int type, long when, long length, PendingIntent p) {
        set(type, when, p);
    }

    public void setAndAllowWhileIdle(int type, long when, PendingIntent p) {
        set(type, when, p);
    }

    public void setExactAndAllowWhileIdle(int type, long when, PendingIntent p) {
        set(type, when, p);
    }

    public void setAlarmClock(AlarmClockInfo i, PendingIntent p) {
        set(RTC, i.time, p);
    }

    public void setRepeating(int type, long when, long every, PendingIntent p) {
        at(type, when, Math.max(every, 1000), p, null);
    }

    public void setInexactRepeating(int type, long when, long every, PendingIntent p) {
        setRepeating(type, when, every, p);
    }

    public void cancel(PendingIntent p) {
        drop(p);
    }

    public void cancel(OnAlarmListener l) {
        drop(l);
    }

    public boolean canScheduleExactAlarms() {
        return true;
    }

    public AlarmClockInfo getNextAlarmClock() {
        return null;
    }

    public void setTime(long ms) {
        throw new SecurityException("only the system sets the time");
    }

    public void setTimeZone(String id) {
        throw new SecurityException("only the system sets the time zone");
    }
}

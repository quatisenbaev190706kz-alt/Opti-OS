package android.animation;

/** Goes on for ever and tells how much time has passed. */
public class TimeAnimator extends ValueAnimator {
    public interface TimeListener {
        void onTimeUpdate(TimeAnimator a, long total, long delta);
    }

    private TimeListener listener;
    private long last = -1;

    public TimeAnimator() {
        setRepeatCount(INFINITE);
        setDuration(1000);
    }

    public void setTimeListener(TimeListener l) {
        listener = l;
    }

    public void start() {
        last = -1;
        super.start();
    }

    void update() {
        long now = getCurrentPlayTime();
        if (listener != null) listener.onTimeUpdate(this, now, last < 0 ? 0 : now - last);
        last = now;
    }
}

package android.os;

/** There is no motor to drive yet. */
public class Vibrator {
    public boolean hasVibrator() {
        return false;
    }

    public void vibrate(long ms) {}
    public void vibrate(long[] pattern, int repeat) {}
    public void cancel() {}
}

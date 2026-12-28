package android.os;

public final class PowerManager {
    public static final int PARTIAL_WAKE_LOCK = 1, SCREEN_DIM_WAKE_LOCK = 6, SCREEN_BRIGHT_WAKE_LOCK = 10, FULL_WAKE_LOCK = 26, PROXIMITY_SCREEN_OFF_WAKE_LOCK = 32, ACQUIRE_CAUSES_WAKEUP = 0x10000000, ON_AFTER_RELEASE = 0x20000000;

    /** Only remembers that it is held: the system decides when to sleep. */
    public final class WakeLock {
        private int held;
        private boolean counts = true;

        public void setReferenceCounted(boolean on) {
            counts = on;
        }

        public void acquire() {
            held = counts ? held + 1 : 1;
        }

        public void acquire(long ms) {
            acquire();
        }

        public void release() {
            release(0);
        }

        public void release(int flags) {
            if (held == 0 && counts) throw new RuntimeException("WakeLock under-locked");
            held = counts ? held - 1 : 0;
        }

        public boolean isHeld() {
            return held > 0;
        }

        public void setWorkSource(Object s) {}
    }

    public WakeLock newWakeLock(int kind, String tag) {
        return new WakeLock();
    }

    public boolean isWakeLockLevelSupported(int kind) {
        return kind == PARTIAL_WAKE_LOCK;
    }

    public boolean isScreenOn() {
        return true;
    }

    public boolean isInteractive() {
        return true;
    }

    public boolean isPowerSaveMode() {
        return false;
    }

    public boolean isDeviceIdleMode() {
        return false;
    }

    public boolean isIgnoringBatteryOptimizations(String pkg) {
        return true;
    }

    public void userActivity(long when, boolean quiet) {}

    public void reboot(String why) {
        throw new SecurityException("only the system restarts the device");
    }
}

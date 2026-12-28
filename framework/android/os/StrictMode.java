package android.os;

/** Only the question whether the main thread may use the network matters here. */
public final class StrictMode {
    private static ThreadPolicy policy = new ThreadPolicy(false);

    private StrictMode() {}

    public static final class ThreadPolicy {
        public static final ThreadPolicy LAX = new ThreadPolicy(true);
        final boolean network;

        private ThreadPolicy(boolean network) {
            this.network = network;
        }

        public static final class Builder {
            private boolean network;

            public Builder() {}

            public Builder(ThreadPolicy p) {
                network = p.network;
            }

            public Builder permitAll() {
                network = true;
                return this;
            }

            public Builder permitNetwork() {
                return permitAll();
            }

            public Builder detectAll() {
                network = false;
                return this;
            }

            public Builder detectNetwork() {
                return detectAll();
            }

            // Disks are not watched, and the log is the only penalty.
            public Builder permitDiskReads() { return this; }
            public Builder permitDiskWrites() { return this; }
            public Builder detectDiskReads() { return this; }
            public Builder detectDiskWrites() { return this; }
            public Builder detectCustomSlowCalls() { return this; }
            public Builder penaltyLog() { return this; }
            public Builder penaltyFlashScreen() { return this; }
            public Builder penaltyDialog() { return this; }

            public Builder penaltyDeath() {
                return this;
            }

            public Builder penaltyDeathOnNetwork() {
                return this;
            }

            public ThreadPolicy build() {
                return new ThreadPolicy(network);
            }
        }
    }

    public static final class VmPolicy {
        public static final class Builder {
            public Builder detectAll() { return this; }
            public Builder detectLeakedClosableObjects() { return this; }
            public Builder detectActivityLeaks() { return this; }
            public Builder penaltyLog() { return this; }
            public Builder penaltyDeath() { return this; }

            public VmPolicy build() {
                return new VmPolicy();
            }
        }
    }

    public static void setThreadPolicy(ThreadPolicy p) {
        policy = p;
    }

    public static ThreadPolicy getThreadPolicy() {
        return policy;
    }

    public static ThreadPolicy allowThreadDiskReads() {
        return policy;
    }

    public static ThreadPolicy allowThreadDiskWrites() {
        return policy;
    }

    public static void setVmPolicy(VmPolicy p) {}
    public static void enableDefaults() {}

    public static boolean opti$network() {
        return policy.network;
    }
}

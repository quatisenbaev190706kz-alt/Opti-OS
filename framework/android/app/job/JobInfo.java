package android.app.job;

import android.content.ComponentName;

public class JobInfo implements android.os.Parcelable {
    public static final int NETWORK_TYPE_NONE = 0, NETWORK_TYPE_ANY = 1, NETWORK_TYPE_UNMETERED = 2;

    private final int id;
    private final ComponentName service;

    private JobInfo(int id, ComponentName c) {
        this.id = id;
        service = c;
    }

    public int getId() {
        return id;
    }

    public ComponentName getService() {
        return service;
    }

    public static final class Builder {
        private final JobInfo j;

        public Builder(int id, ComponentName c) {
            j = new JobInfo(id, c);
        }

        public Builder setRequiredNetworkType(int t) {
            return this;
        }

        public Builder setRequiresCharging(boolean on) {
            return this;
        }

        public Builder setRequiresDeviceIdle(boolean on) {
            return this;
        }

        public Builder setMinimumLatency(long ms) {
            return this;
        }

        public Builder setOverrideDeadline(long ms) {
            return this;
        }

        public Builder setPeriodic(long ms) {
            return this;
        }

        public Builder setPersisted(boolean on) {
            return this;
        }

        public Builder setBackoffCriteria(long ms, int how) {
            return this;
        }

        public Builder setExtras(android.os.PersistableBundle b) {
            return this;
        }

        public JobInfo build() {
            return j;
        }
    }
}

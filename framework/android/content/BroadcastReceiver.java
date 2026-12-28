package android.content;

import android.os.Bundle;
import android.os.IBinder;

public abstract class BroadcastReceiver {
    /** What one receiver leaves for the next. */
    public static class PendingResult {
        int code;
        String data;
        Bundle extras;
        boolean aborted;
        private final boolean ordered;
        private Runnable then;
        private boolean finished;

        public PendingResult(boolean ordered, int code, String data, Bundle extras) {
            this.ordered = ordered;
            this.code = code;
            this.data = data;
            this.extras = extras;
        }

        /** What to do once the receiver is done. */
        public void opti$then(Runnable r) {
            if (finished) r.run();
            else then = r;
        }

        public final void finish() {
            if (finished) return;
            finished = true;
            if (then != null) then.run();
        }

        public final void setResultCode(int c) {
            code = c;
        }

        public final int getResultCode() {
            return code;
        }

        public final void setResultData(String s) {
            data = s;
        }

        public final String getResultData() {
            return data;
        }

        public final void setResultExtras(Bundle b) {
            extras = b;
        }

        public final Bundle getResultExtras(boolean make) {
            if (extras == null && make) extras = new Bundle();
            return extras;
        }

        public final void setResult(int c, String d, Bundle e) {
            code = c;
            data = d;
            extras = e;
        }

        public final boolean getAbortBroadcast() {
            return aborted;
        }

        public final void abortBroadcast() {
            aborted = true;
        }

        public final void clearAbortBroadcast() {
            aborted = false;
        }
    }

    private PendingResult now;
    private boolean async;

    public abstract void onReceive(Context c, Intent i);

    /** For opti.Parts. */
    public final void opti$receive(Context c, Intent i, PendingResult r) {
        now = r;
        async = false;
        try {
            onReceive(c, i);
        } finally {
            now = null;
        }
        if (!async) r.finish();
    }

    public final PendingResult goAsync() {
        async = true;
        return now;
    }

    public IBinder peekService(Context c, Intent i) {
        return opti.Parts.peek(i);
    }

    public final void setResultCode(int c) {
        now.code = c;
    }

    public final int getResultCode() {
        return now == null ? 0 : now.code;
    }

    public final void setResultData(String s) {
        now.data = s;
    }

    public final String getResultData() {
        return now == null ? null : now.data;
    }

    public final void setResultExtras(Bundle b) {
        now.extras = b;
    }

    public final Bundle getResultExtras(boolean make) {
        return now == null ? null : now.getResultExtras(make);
    }

    public final void setResult(int c, String d, Bundle e) {
        now.setResult(c, d, e);
    }

    public final boolean getAbortBroadcast() {
        return now != null && now.aborted;
    }

    public final void abortBroadcast() {
        now.aborted = true;
    }

    public final void clearAbortBroadcast() {
        if (now != null) now.aborted = false;
    }

    public final boolean isOrderedBroadcast() {
        return now != null && now.ordered;
    }

    public final boolean isInitialStickyBroadcast() {
        return false;
    }

    public final void setOrderedHint(boolean on) {}
    public final void setDebugUnregister(boolean on) {}
}

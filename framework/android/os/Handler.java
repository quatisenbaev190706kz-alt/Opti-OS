package android.os;

public class Handler {
    public interface Callback {
        boolean handleMessage(Message m);
    }

    private final Callback callback;

    public Handler() {
        this(null, null);
    }

    public Handler(Callback c) {
        this(null, c);
    }

    public Handler(Looper l) {
        this(l, null);
    }

    public Handler(Looper l, Callback c) {
        callback = c;
    }

    public void handleMessage(Message m) {}

    public void dispatchMessage(Message m) {
        if (m.callback != null) m.callback.run();
        else if (callback == null || !callback.handleMessage(m)) handleMessage(m);
    }

    public final Looper getLooper() {
        return Looper.getMainLooper();
    }

    public final Message obtainMessage() {
        return Message.obtain(this);
    }

    public final Message obtainMessage(int what) {
        return Message.obtain(this, what);
    }

    public final Message obtainMessage(int what, Object obj) {
        return Message.obtain(this, what, obj);
    }

    public final Message obtainMessage(int what, int arg1, int arg2) {
        Message m = Message.obtain(this, what);
        m.arg1 = arg1;
        m.arg2 = arg2;
        return m;
    }

    public boolean sendMessageAtTime(Message m, long when) {
        m.target = this;
        m.when = when;
        getLooper().add(m);
        return true;
    }

    public final boolean sendMessageDelayed(Message m, long ms) {
        return sendMessageAtTime(m, SystemClock.uptimeMillis() + Math.max(0, ms));
    }

    public final boolean sendMessage(Message m) {
        return sendMessageDelayed(m, 0);
    }

    public final boolean sendEmptyMessage(int what) {
        return sendMessageDelayed(obtainMessage(what), 0);
    }

    public final boolean sendEmptyMessageDelayed(int what, long ms) {
        return sendMessageDelayed(obtainMessage(what), ms);
    }

    public final boolean post(Runnable r) {
        return sendMessageDelayed(Message.obtain(this, r), 0);
    }

    public final boolean postDelayed(Runnable r, long ms) {
        return sendMessageDelayed(Message.obtain(this, r), ms);
    }

    public final boolean postAtTime(Runnable r, long when) {
        return sendMessageAtTime(Message.obtain(this, r), when);
    }

    public final void removeCallbacks(Runnable r) {
        getLooper().remove(this, r, 0, null, false);
    }

    public final void removeMessages(int what) {
        getLooper().remove(this, null, what, null, false);
    }

    public final void removeCallbacksAndMessages(Object token) {
        getLooper().remove(this, null, 0, token, true);
    }

    public final boolean hasMessages(int what) {
        for (Message m : getLooper().queue) if (m.target == this && m.callback == null && m.what == what) return true;
        return false;
    }
}

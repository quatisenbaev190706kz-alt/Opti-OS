package android.os;

public class Handler {
    public interface Callback {
        boolean handleMessage(Message m);
    }

    private final Looper looper;
    private final Callback callback;

    public Handler() {
        this((Callback) null);
    }

    public Handler(Callback c) {
        looper = Looper.myLooper();
        if (looper == null) throw new RuntimeException("Can't create handler inside thread that has not called Looper.prepare()");
        callback = c;
    }

    public Handler(Looper l) {
        this(l, null);
    }

    public Handler(Looper l, Callback c) {
        if (l == null) throw new NullPointerException("looper");
        looper = l;
        callback = c;
    }

    public void handleMessage(Message m) {}

    public void dispatchMessage(Message m) {
        if (m.callback != null) m.callback.run();
        else if (callback == null || !callback.handleMessage(m)) handleMessage(m);
    }

    public final Looper getLooper() {
        return looper;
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

    public final Message obtainMessage(int what, int arg1, int arg2, Object obj) {
        return Message.obtain(this, what, arg1, arg2, obj);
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
        return looper.add(m);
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

    public final boolean postAtTime(Runnable r, Object token, long when) {
        Message m = Message.obtain(this, r);
        m.obj = token;
        return sendMessageAtTime(m, when);
    }

    public final boolean postAtFrontOfQueue(Runnable r) {
        return sendMessageAtTime(Message.obtain(this, r), 0);
    }

    public final boolean sendMessageAtFrontOfQueue(Message m) {
        return sendMessageAtTime(m, 0);
    }

    public final boolean sendEmptyMessageAtTime(int what, long when) {
        return sendMessageAtTime(obtainMessage(what), when);
    }

    public final void removeCallbacks(Runnable r, Object token) {
        looper.remove(this, r, 0, token, false);
    }

    public final void removeMessages(int what, Object obj) {
        looper.remove(this, null, what, obj, false);
    }

    public String getMessageName(Message m) {
        return m.callback != null ? m.callback.getClass().getName() : "0x" + Integer.toHexString(m.what);
    }

    public final void removeCallbacks(Runnable r) {
        looper.remove(this, r, 0, null, false);
    }

    public final void removeMessages(int what) {
        looper.remove(this, null, what, null, false);
    }

    public final void removeCallbacksAndMessages(Object token) {
        looper.remove(this, null, 0, token, true);
    }

    public final boolean hasMessages(int what) {
        return looper.has(this, what);
    }
}

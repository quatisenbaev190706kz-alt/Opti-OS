package android.os;

public final class Message implements Parcelable {
    public int what, arg1, arg2, sendingUid = -1;
    public Object obj;
    public Messenger replyTo;
    private Bundle data;
    Handler target;
    Runnable callback;
    long when;

    public static Message obtain() {
        return new Message();
    }

    public static Message obtain(Handler h) {
        Message m = new Message();
        m.target = h;
        return m;
    }

    public static Message obtain(Handler h, int what) {
        Message m = obtain(h);
        m.what = what;
        return m;
    }

    public static Message obtain(Handler h, int what, Object obj) {
        Message m = obtain(h, what);
        m.obj = obj;
        return m;
    }

    public static Message obtain(Handler h, int what, int arg1, int arg2) {
        return obtain(h, what, arg1, arg2, null);
    }

    public static Message obtain(Handler h, int what, int arg1, int arg2, Object obj) {
        Message m = obtain(h, what, obj);
        m.arg1 = arg1;
        m.arg2 = arg2;
        return m;
    }

    public static Message obtain(Message o) {
        Message m = new Message();
        m.copyFrom(o);
        m.target = o.target;
        m.callback = o.callback;
        return m;
    }

    public static Message obtain(Handler h, Runnable r) {
        Message m = obtain(h);
        m.callback = r;
        return m;
    }

    public void sendToTarget() {
        target.sendMessage(this);
    }

    public Handler getTarget() {
        return target;
    }

    public void setTarget(Handler h) {
        target = h;
    }

    public Runnable getCallback() {
        return callback;
    }

    public void setData(Bundle b) {
        data = b;
    }

    public Bundle getData() {
        if (data == null) data = new Bundle();
        return data;
    }

    public Bundle peekData() {
        return data;
    }

    public void copyFrom(Message m) {
        what = m.what;
        arg1 = m.arg1;
        arg2 = m.arg2;
        obj = m.obj;
        replyTo = m.replyTo;
        data = m.data;
    }

    public boolean isAsynchronous() {
        return false;
    }

    public void setAsynchronous(boolean on) {}

    public long getWhen() {
        return when;
    }

    public void recycle() {}

    public String toString() {
        return "{ what=" + what + " arg1=" + arg1 + " arg2=" + arg2 + " obj=" + obj + " }";
    }
}

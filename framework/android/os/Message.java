package android.os;

public final class Message {
    public int what, arg1, arg2;
    public Object obj;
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

    public void setData(Bundle b) {
        obj = b;
    }

    public Bundle getData() {
        return obj instanceof Bundle ? (Bundle) obj : new Bundle();
    }

    public long getWhen() {
        return when;
    }

    public void recycle() {}
}

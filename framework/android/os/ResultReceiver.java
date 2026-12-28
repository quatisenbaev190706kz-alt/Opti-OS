package android.os;

public class ResultReceiver implements Parcelable {
    private final Handler handler;

    public ResultReceiver(Handler h) {
        handler = h;
    }

    public void send(final int code, final Bundle b) {
        if (handler == null) {
            onReceiveResult(code, b);
            return;
        }
        handler.post(new Runnable() {
            public void run() {
                onReceiveResult(code, b);
            }
        });
    }

    protected void onReceiveResult(int code, Bundle b) {}
}

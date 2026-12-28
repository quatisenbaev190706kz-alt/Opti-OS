package android.content;

import android.os.Bundle;
import android.os.Handler;

public class IntentSender implements android.os.Parcelable {
    public static class SendIntentException extends android.util.AndroidException {
        public SendIntentException() {}

        public SendIntentException(String s) {
            super(s);
        }

        public SendIntentException(Exception cause) {
            super(cause);
        }
    }

    public interface OnFinished {
        void onSendFinished(IntentSender s, Intent i, int code, String data, Bundle b);
    }

    private final android.app.PendingIntent of;

    public IntentSender(android.app.PendingIntent p) {
        of = p;
    }

    public void sendIntent(Context c, int code, Intent i, OnFinished f, Handler h) throws SendIntentException {
        try {
            of.send(c, code, i);
        } catch (android.app.PendingIntent.CanceledException e) {
            throw new SendIntentException(e);
        }
    }

    public String getCreatorPackage() {
        return of.getCreatorPackage();
    }

    public String getTargetPackage() {
        return getCreatorPackage();
    }
}

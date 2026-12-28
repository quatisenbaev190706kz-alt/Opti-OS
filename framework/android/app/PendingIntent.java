package android.app;

import android.content.Context;
import android.content.Intent;
import android.content.IntentSender;
import android.os.Bundle;
import android.os.Handler;
import java.util.ArrayList;

public final class PendingIntent implements android.os.Parcelable {
    public static final int FLAG_ONE_SHOT = 0x40000000, FLAG_NO_CREATE = 0x20000000, FLAG_CANCEL_CURRENT = 0x10000000, FLAG_UPDATE_CURRENT = 0x8000000, FLAG_IMMUTABLE = 0x4000000, FLAG_MUTABLE = 0x2000000;

    public static class CanceledException extends android.util.AndroidException {
        public CanceledException() {}

        public CanceledException(String s) {
            super(s);
        }

        public CanceledException(Exception cause) {
            super(cause);
        }
    }

    public interface OnFinished {
        void onSendFinished(PendingIntent p, Intent i, int code, String data, Bundle b);
    }

    private static final ArrayList<PendingIntent> all = new ArrayList<PendingIntent>();

    private final Context context;
    private final int kind, code, flags;
    private Intent[] intents;
    private boolean canceled;

    private PendingIntent(Context c, int kind, int code, Intent[] v, int flags) {
        context = c.getApplicationContext();
        this.kind = kind;
        this.code = code;
        this.flags = flags;
        intents = v;
    }

    /** The same one again for the same intent and number, as the flags say. */
    private static PendingIntent get(Context c, int kind, int code, Intent[] v, int flags) {
        PendingIntent old = null;
        for (PendingIntent p : all) if (p.kind == kind && p.code == code && p.intents[p.intents.length - 1].filterEquals(v[v.length - 1])) old = p;
        if (old != null && (flags & FLAG_CANCEL_CURRENT) != 0) {
            old.cancel();
            old = null;
        }
        if (old != null && (flags & FLAG_UPDATE_CURRENT) != 0) old.intents = v;
        if (old != null || (flags & FLAG_NO_CREATE) != 0) return old;
        for (int i = 0; i < v.length; i++) v[i] = new Intent(v[i]);
        PendingIntent p = new PendingIntent(c, kind, code, v, flags);
        all.add(p);
        return p;
    }

    public static PendingIntent getActivity(Context c, int code, Intent i, int flags) {
        return get(c, 0, code, new Intent[] {i}, flags);
    }

    public static PendingIntent getActivity(Context c, int code, Intent i, int flags, Bundle options) {
        return getActivity(c, code, i, flags);
    }

    public static PendingIntent getActivities(Context c, int code, Intent[] v, int flags) {
        return get(c, 0, code, v.clone(), flags);
    }

    public static PendingIntent getActivities(Context c, int code, Intent[] v, int flags, Bundle options) {
        return getActivities(c, code, v, flags);
    }

    public static PendingIntent getBroadcast(Context c, int code, Intent i, int flags) {
        return get(c, 1, code, new Intent[] {i}, flags);
    }

    public static PendingIntent getService(Context c, int code, Intent i, int flags) {
        return get(c, 2, code, new Intent[] {i}, flags);
    }

    public static PendingIntent getForegroundService(Context c, int code, Intent i, int flags) {
        return getService(c, code, i, flags);
    }

    public IntentSender getIntentSender() {
        return new IntentSender(this);
    }

    public void cancel() {
        canceled = true;
        all.remove(this);
    }

    public void send() throws CanceledException {
        send(context, 0, null, null, null);
    }

    public void send(int code) throws CanceledException {
        send(context, code, null, null, null);
    }

    public void send(Context c, int code, Intent more) throws CanceledException {
        send(c, code, more, null, null);
    }

    public void send(int code, OnFinished f, Handler h) throws CanceledException {
        send(context, code, null, f, h);
    }

    public void send(Context c, int code, Intent more, OnFinished f, Handler h) throws CanceledException {
        if (canceled) throw new CanceledException();
        if ((flags & FLAG_ONE_SHOT) != 0) cancel();
        for (Intent i : intents) {
            Intent r = new Intent(i);
            if (more != null) r.fillIn(more, 0);
            if (kind == 0) context.startActivity(r);
            else if (kind == 2) context.startService(r);
            else context.sendBroadcast(r);
        }
        if (f != null) f.onSendFinished(this, intents[intents.length - 1], code, null, null);
    }

    public void send(Context c, int code, Intent more, OnFinished f, Handler h, String permission) throws CanceledException {
        send(c, code, more, f, h);
    }

    public void send(Context c, int code, Intent more, OnFinished f, Handler h, String permission, Bundle options) throws CanceledException {
        send(c, code, more, f, h);
    }

    public String getTargetPackage() {
        return getCreatorPackage();
    }

    public String getCreatorPackage() {
        return context.getPackageName();
    }

    public int getCreatorUid() {
        return android.os.Process.myUid();
    }

    public static void writePendingIntentOrNullToParcel(PendingIntent p, android.os.Parcel out) {
        out.writeParcelable(p, 0);
    }

    public static PendingIntent readPendingIntentOrNullFromParcel(android.os.Parcel in) {
        return in.readParcelable(null);
    }
}

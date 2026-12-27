package android.content;

import android.os.Bundle;

public class Intent implements android.os.Parcelable {
    public static final String ACTION_MAIN = "android.intent.action.MAIN";
    public static final String ACTION_VIEW = "android.intent.action.VIEW";
    public static final String ACTION_SEND = "android.intent.action.SEND";
    public static final String EXTRA_TEXT = "android.intent.extra.TEXT";
    public static final int FLAG_ACTIVITY_NEW_TASK = 0x10000000;
    public static final int FLAG_ACTIVITY_CLEAR_TOP = 0x04000000;
    public static final int FLAG_ACTIVITY_SINGLE_TOP = 0x20000000;

    private String action;
    private ComponentName component;
    private Bundle extras;
    private int flags;

    public Intent() {}

    public Intent(String action) {
        this.action = action;
    }

    public Intent(Context c, Class<?> cls) {
        component = new ComponentName(c, cls);
    }

    public Intent setAction(String a) {
        action = a;
        return this;
    }

    public String getAction() {
        return action;
    }

    public Intent setClass(Context c, Class<?> cls) {
        component = new ComponentName(c, cls);
        return this;
    }

    public ComponentName getComponent() {
        return component;
    }

    public Intent setFlags(int f) {
        flags = f;
        return this;
    }

    public Intent addFlags(int f) {
        flags |= f;
        return this;
    }

    public int getFlags() {
        return flags;
    }

    private Bundle extras() {
        if (extras == null) extras = new Bundle();
        return extras;
    }

    public Bundle getExtras() {
        return extras;
    }

    public Intent putExtras(Bundle b) {
        extras().putAll(b);
        return this;
    }

    public boolean hasExtra(String k) {
        return extras != null && extras.containsKey(k);
    }

    public Intent putExtra(String k, String v) {
        extras().putString(k, v);
        return this;
    }

    public Intent putExtra(String k, int v) {
        extras().putInt(k, v);
        return this;
    }

    public Intent putExtra(String k, long v) {
        extras().putLong(k, v);
        return this;
    }

    public Intent putExtra(String k, float v) {
        extras().putFloat(k, v);
        return this;
    }

    public Intent putExtra(String k, double v) {
        extras().putDouble(k, v);
        return this;
    }

    public Intent putExtra(String k, boolean v) {
        extras().putBoolean(k, v);
        return this;
    }

    public Intent putExtra(String k, java.io.Serializable v) {
        extras().putSerializable(k, v);
        return this;
    }

    public String getStringExtra(String k) {
        return extras().getString(k);
    }

    public int getIntExtra(String k, int other) {
        return extras().getInt(k, other);
    }

    public long getLongExtra(String k, long other) {
        return extras().getLong(k, other);
    }

    public float getFloatExtra(String k, float other) {
        return extras().getFloat(k, other);
    }

    public double getDoubleExtra(String k, double other) {
        return extras().getDouble(k, other);
    }

    public boolean getBooleanExtra(String k, boolean other) {
        return extras().getBoolean(k, other);
    }

    public java.io.Serializable getSerializableExtra(String k) {
        return extras().getSerializable(k);
    }
}

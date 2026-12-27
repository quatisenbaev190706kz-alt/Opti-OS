package android.content;

import android.content.res.Resources;

public class ContextWrapper extends Context {
    private Context base;

    public ContextWrapper(Context base) {
        this.base = base;
    }

    protected void attachBaseContext(Context c) {
        base = c;
    }

    public Context getBaseContext() {
        return base;
    }

    public Resources getResources() {
        return base.getResources();
    }

    public String getPackageName() {
        return base.getPackageName();
    }

    public Context getApplicationContext() {
        return base.getApplicationContext();
    }

    public Object getSystemService(String name) {
        return base.getSystemService(name);
    }

    public SharedPreferences getSharedPreferences(String name, int mode) {
        return base.getSharedPreferences(name, mode);
    }

    public void startActivity(Intent i) {
        base.startActivity(i);
    }
}

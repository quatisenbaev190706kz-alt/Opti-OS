package android.content;

import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.os.Bundle;
import android.os.Handler;
import java.io.File;

public class ContextWrapper extends Context {
    private Context base;

    public ContextWrapper(Context base) {
        this.base = base;
    }

    protected void attachBaseContext(Context c) {
        if (base != null) throw new IllegalStateException("Base context already set");
        base = c;
    }

    public Context getBaseContext() {
        return base;
    }

    public Resources getResources() {
        return base.getResources();
    }

    public Resources.Theme getTheme() {
        return base.getTheme();
    }

    public void setTheme(int id) {
        base.setTheme(id);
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

    public PackageManager getPackageManager() {
        return base.getPackageManager();
    }

    public ContentResolver getContentResolver() {
        return base.getContentResolver();
    }

    public File getFilesDir() {
        return base.getFilesDir();
    }

    public void startActivity(Intent i, Bundle options) {
        base.startActivity(i, options);
    }

    public void sendBroadcast(Intent i) {
        base.sendBroadcast(i);
    }

    public void sendOrderedBroadcast(Intent i, String permission, BroadcastReceiver last, Handler h, int code, String data, Bundle extras) {
        base.sendOrderedBroadcast(i, permission, last, h, code, data, extras);
    }

    public Intent registerReceiver(BroadcastReceiver r, IntentFilter f, String permission, Handler h) {
        return base.registerReceiver(r, f, permission, h);
    }

    public void unregisterReceiver(BroadcastReceiver r) {
        base.unregisterReceiver(r);
    }

    public ComponentName startService(Intent i) {
        return base.startService(i);
    }

    public boolean stopService(Intent i) {
        return base.stopService(i);
    }

    public boolean bindService(Intent i, ServiceConnection c, int flags) {
        return base.bindService(i, c, flags);
    }

    public void unbindService(ServiceConnection c) {
        base.unbindService(c);
    }
}

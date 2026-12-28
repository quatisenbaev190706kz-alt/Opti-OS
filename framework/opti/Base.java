package opti;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.os.Bundle;
import android.os.Handler;
import java.io.File;

/** The context below all others. */
final class Base extends Context {
    private static final PackageManager PACKAGES = new PackageManager() {};
    private final ContentResolver resolver = new ContentResolver(this) {};
    private Resources.Theme theme;
    /** What was bound and registered through this one is dropped with it. */
    private final Object owner;

    Base(Object owner) {
        this.owner = owner;
    }

    public Resources getResources() {
        return Resources.getSystem();
    }

    public Resources.Theme getTheme() {
        if (theme == null) {
            theme = getResources().newTheme();
            theme.applyStyle(Host.defaultTheme(Packages.app().theme), true);
        }
        return theme;
    }

    public void setTheme(int id) {
        getTheme().applyStyle(id, true);
    }

    public String getPackageName() {
        return Native.packageName();
    }

    public Context getApplicationContext() {
        return Host.app();
    }

    public Object getSystemService(String name) {
        return Services.get(this, name);
    }

    public SharedPreferences getSharedPreferences(String name, int mode) {
        return Prefs.open(name);
    }

    public PackageManager getPackageManager() {
        return PACKAGES;
    }

    public ContentResolver getContentResolver() {
        return resolver;
    }

    public File getFilesDir() {
        File f = new File(Files.home(), "files");
        f.mkdirs();
        return f;
    }

    public void startActivity(Intent i, Bundle options) {
        Host.start(i, null, -1);
    }

    public void sendBroadcast(Intent i) {
        Parts.send(i, false, null, null, 0, null, null);
    }

    public void sendOrderedBroadcast(Intent i, String permission, BroadcastReceiver last, Handler h, int code, String data, Bundle extras) {
        Parts.send(i, true, last, h, code, data, extras);
    }

    public Intent registerReceiver(BroadcastReceiver r, IntentFilter f, String permission, Handler h) {
        return Parts.register(owner, r, f, h);
    }

    public void unregisterReceiver(BroadcastReceiver r) {
        Parts.unregister(r);
    }

    public ComponentName startService(Intent i) {
        return Parts.start(i);
    }

    public boolean stopService(Intent i) {
        return Parts.stop(i);
    }

    public boolean bindService(Intent i, ServiceConnection c, int flags) {
        return Parts.bind(owner, i, c, flags);
    }

    public void unbindService(ServiceConnection c) {
        Parts.unbind(c);
    }
}

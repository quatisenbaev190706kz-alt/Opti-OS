package android.content;

import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.AssetManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import opti.Packages;

public abstract class Context {
    public static final int MODE_PRIVATE = 0, MODE_WORLD_READABLE = 1, MODE_WORLD_WRITEABLE = 2, MODE_MULTI_PROCESS = 4, MODE_ENABLE_WRITE_AHEAD_LOGGING = 8, MODE_APPEND = 0x8000;
    public static final int BIND_AUTO_CREATE = 1, BIND_DEBUG_UNBIND = 2, BIND_NOT_FOREGROUND = 4, BIND_ABOVE_CLIENT = 8, BIND_IMPORTANT = 0x40;
    public static final int CONTEXT_INCLUDE_CODE = 1, CONTEXT_IGNORE_SECURITY = 2, CONTEXT_RESTRICTED = 4;
    public static final String LAYOUT_INFLATER_SERVICE = "layout_inflater", WINDOW_SERVICE = "window", VIBRATOR_SERVICE = "vibrator", INPUT_METHOD_SERVICE = "input_method", CONNECTIVITY_SERVICE = "connectivity";
    public static final String ACTIVITY_SERVICE = "activity", ALARM_SERVICE = "alarm", NOTIFICATION_SERVICE = "notification", CLIPBOARD_SERVICE = "clipboard", POWER_SERVICE = "power", AUDIO_SERVICE = "audio";
    public static final String SENSOR_SERVICE = "sensor", LOCATION_SERVICE = "location", TELEPHONY_SERVICE = "phone", WIFI_SERVICE = "wifi", BLUETOOTH_SERVICE = "bluetooth", CAMERA_SERVICE = "camera", NFC_SERVICE = "nfc";
    public static final String ACCESSIBILITY_SERVICE = "accessibility", KEYGUARD_SERVICE = "keyguard", SEARCH_SERVICE = "search", UI_MODE_SERVICE = "uimode", DOWNLOAD_SERVICE = "download", STORAGE_SERVICE = "storage";
    public static final String ACCOUNT_SERVICE = "account", BATTERY_SERVICE = "batterymanager", DISPLAY_SERVICE = "display", INPUT_SERVICE = "input", JOB_SCHEDULER_SERVICE = "jobscheduler", USER_SERVICE = "user", DEVICE_POLICY_SERVICE = "device_policy";

    // --- what every kind of context does in its own way ---

    public abstract Resources getResources();
    public abstract Resources.Theme getTheme();
    public abstract void setTheme(int id);
    public abstract String getPackageName();
    public abstract Context getApplicationContext();
    public abstract Object getSystemService(String name);
    public abstract SharedPreferences getSharedPreferences(String name, int mode);
    public abstract PackageManager getPackageManager();
    public abstract ContentResolver getContentResolver();
    public abstract File getFilesDir();
    public abstract void startActivity(Intent i, Bundle options);
    public abstract void sendBroadcast(Intent i);
    public abstract void sendOrderedBroadcast(Intent i, String permission, BroadcastReceiver last, Handler h, int code, String data, Bundle extras);
    public abstract Intent registerReceiver(BroadcastReceiver r, IntentFilter f, String permission, Handler h);
    public abstract void unregisterReceiver(BroadcastReceiver r);
    public abstract ComponentName startService(Intent i);
    public abstract boolean stopService(Intent i);
    public abstract boolean bindService(Intent i, ServiceConnection c, int flags);
    public abstract void unbindService(ServiceConnection c);

    // --- the rest follows from that ---

    @SuppressWarnings("unchecked")
    public final <T> T getSystemService(Class<T> c) {
        String n = getSystemServiceName(c);
        return n == null ? null : (T) getSystemService(n);
    }

    public String getSystemServiceName(Class<?> c) {
        return opti.Services.name(c.getName());
    }

    public void startActivity(Intent i) {
        startActivity(i, null);
    }

    public void startActivities(Intent[] v) {
        startActivities(v, null);
    }

    public void startActivities(Intent[] v, Bundle options) {
        for (Intent i : v) startActivity(i, options);
    }

    public void startIntentSender(IntentSender s, Intent i, int mask, int values, int extra) throws IntentSender.SendIntentException {
        s.sendIntent(this, 0, i, null, null);
    }

    public void startIntentSender(IntentSender s, Intent i, int mask, int values, int extra, Bundle options) throws IntentSender.SendIntentException {
        s.sendIntent(this, 0, i, null, null);
    }

    public ComponentName startForegroundService(Intent i) {
        return startService(i);
    }

    public boolean startInstrumentation(ComponentName c, String file, Bundle args) {
        return false;
    }

    public void sendBroadcast(Intent i, String permission) {
        sendBroadcast(i);
    }

    public void sendOrderedBroadcast(Intent i, String permission) {
        sendOrderedBroadcast(i, permission, null, null, 0, null, null);
    }

    public void sendStickyBroadcast(Intent i) {
        sendBroadcast(i);
    }

    public void removeStickyBroadcast(Intent i) {}

    public Intent registerReceiver(BroadcastReceiver r, IntentFilter f) {
        return registerReceiver(r, f, null, null);
    }

    public Intent registerReceiver(BroadcastReceiver r, IntentFilter f, int flags) {
        return registerReceiver(r, f, null, null);
    }

    public Intent registerReceiver(BroadcastReceiver r, IntentFilter f, String permission, Handler h, int flags) {
        return registerReceiver(r, f, permission, h);
    }

    public int checkSelfPermission(String name) {
        return Packages.granted(name);
    }

    public int checkPermission(String name, int pid, int uid) {
        return checkSelfPermission(name);
    }

    public int checkCallingPermission(String name) {
        return checkSelfPermission(name);
    }

    public int checkCallingOrSelfPermission(String name) {
        return checkSelfPermission(name);
    }

    public void enforceCallingOrSelfPermission(String name, String message) {
        if (checkSelfPermission(name) != PackageManager.PERMISSION_GRANTED) throw new SecurityException((message == null ? "" : message + ": ") + "requires " + name);
    }

    public void enforceCallingPermission(String name, String message) {
        enforceCallingOrSelfPermission(name, message);
    }

    public int checkUriPermission(android.net.Uri u, int pid, int uid, int flags) {
        return PackageManager.PERMISSION_GRANTED;
    }

    public void grantUriPermission(String pkg, android.net.Uri u, int flags) {}
    public void revokeUriPermission(android.net.Uri u, int flags) {}

    public AssetManager getAssets() {
        return getResources().getAssets();
    }

    public ApplicationInfo getApplicationInfo() {
        return Packages.app();
    }

    public Looper getMainLooper() {
        return Looper.getMainLooper();
    }

    public java.util.concurrent.Executor getMainExecutor() {
        return new java.util.concurrent.Executor() {
            private final Handler h = new Handler(Looper.getMainLooper());

            public void execute(Runnable r) {
                h.post(r);
            }
        };
    }

    public ClassLoader getClassLoader() {
        return ClassLoader.getSystemClassLoader();
    }

    public String getPackageCodePath() {
        return getApplicationInfo().sourceDir;
    }

    public String getPackageResourcePath() {
        return getApplicationInfo().publicSourceDir;
    }

    public String getOpPackageName() {
        return getPackageName();
    }

    public String getAttributionTag() {
        return null;
    }

    public final String getString(int id) {
        return getResources().getString(id);
    }

    public final String getString(int id, Object... args) {
        return getResources().getString(id, args);
    }

    public final CharSequence getText(int id) {
        return getResources().getText(id);
    }

    public final int getColor(int id) {
        return getResources().getColor(id, getTheme());
    }

    public final ColorStateList getColorStateList(int id) {
        return getResources().getColorStateList(id, getTheme());
    }

    public final Drawable getDrawable(int id) {
        return getResources().getDrawable(id, getTheme());
    }

    public final TypedArray obtainStyledAttributes(int[] attrs) {
        return getTheme().obtainStyledAttributes(attrs);
    }

    public final TypedArray obtainStyledAttributes(int style, int[] attrs) {
        return getTheme().obtainStyledAttributes(style, attrs);
    }

    public final TypedArray obtainStyledAttributes(AttributeSet set, int[] attrs) {
        return getTheme().obtainStyledAttributes(set, attrs, 0, 0);
    }

    public final TypedArray obtainStyledAttributes(AttributeSet set, int[] attrs, int attr, int style) {
        return getTheme().obtainStyledAttributes(set, attrs, attr, style);
    }

    public Context createPackageContext(String pkg, int flags) throws PackageManager.NameNotFoundException {
        if (!pkg.equals(getPackageName())) throw new PackageManager.NameNotFoundException(pkg);
        return this;
    }

    public Context createConfigurationContext(Configuration c) {
        return this;
    }

    public Context createDeviceProtectedStorageContext() {
        return this;
    }

    public Context createDisplayContext(android.view.Display d) {
        return this;
    }

    public boolean isDeviceProtectedStorage() {
        return false;
    }

    public boolean isRestricted() {
        return false;
    }

    public void registerComponentCallbacks(ComponentCallbacks c) {
        ((android.app.Application) getApplicationContext()).opti$callbacks.add(c);
    }

    public void unregisterComponentCallbacks(ComponentCallbacks c) {
        ((android.app.Application) getApplicationContext()).opti$callbacks.remove(c);
    }

    // --- files: all in the app's own directory, there is no shared storage ---

    public File getDataDir() {
        return getFilesDir().getParentFile();
    }

    private File sub(String name) {
        File f = new File(getDataDir(), name);
        f.mkdirs();
        return f;
    }

    public File getDir(String name, int mode) {
        return sub("app_" + name);
    }

    public File getCacheDir() {
        return sub("cache");
    }

    public File getCodeCacheDir() {
        return sub("code_cache");
    }

    public File getNoBackupFilesDir() {
        return sub("no_backup");
    }

    public File getObbDir() {
        return sub("obb");
    }

    public File[] getObbDirs() {
        return new File[] {getObbDir()};
    }

    public File getExternalCacheDir() {
        return sub("external/cache");
    }

    public File[] getExternalCacheDirs() {
        return new File[] {getExternalCacheDir()};
    }

    public File getExternalFilesDir(String type) {
        return sub("external/files" + (type == null ? "" : "/" + type));
    }

    public File[] getExternalFilesDirs(String type) {
        return new File[] {getExternalFilesDir(type)};
    }

    public File[] getExternalMediaDirs() {
        return new File[] {sub("external/media")};
    }

    public File getFileStreamPath(String name) {
        return new File(getFilesDir(), name);
    }

    private File file(String name) {
        if (name.indexOf('/') >= 0) throw new IllegalArgumentException("File " + name + " contains a path separator");
        return new File(getFilesDir(), name);
    }

    public FileInputStream openFileInput(String name) throws FileNotFoundException {
        return new FileInputStream(file(name));
    }

    public FileOutputStream openFileOutput(String name, int mode) throws FileNotFoundException {
        return new FileOutputStream(file(name), (mode & MODE_APPEND) != 0);
    }

    public boolean deleteFile(String name) {
        return file(name).delete();
    }

    public String[] fileList() {
        String[] l = getFilesDir().list();
        return l == null ? new String[0] : l;
    }

    public File getDatabasePath(String name) {
        return name.startsWith("/") ? new File(name) : new File(sub("databases"), name);
    }

    public String[] databaseList() {
        String[] l = sub("databases").list();
        return l == null ? new String[0] : l;
    }

    public boolean deleteDatabase(String name) {
        return SQLiteDatabase.deleteDatabase(getDatabasePath(name));
    }

    public SQLiteDatabase openOrCreateDatabase(String name, int mode, SQLiteDatabase.CursorFactory f) {
        return SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name), f);
    }

    public SQLiteDatabase openOrCreateDatabase(String name, int mode, SQLiteDatabase.CursorFactory f, android.database.DatabaseErrorHandler h) {
        return openOrCreateDatabase(name, mode, f);
    }

    public boolean deleteSharedPreferences(String name) {
        return getSharedPreferences(name, 0).edit().clear().commit();
    }

    // There are no pictures behind the apps to change.
    public Drawable getWallpaper() {
        return new android.graphics.drawable.ColorDrawable(0xff10363d);
    }

    public Drawable peekWallpaper() {
        return getWallpaper();
    }

    public int getWallpaperDesiredMinimumWidth() {
        return opti.Host.width;
    }

    public int getWallpaperDesiredMinimumHeight() {
        return opti.Host.height;
    }

    public void setWallpaper(android.graphics.Bitmap b) throws java.io.IOException {}
    public void setWallpaper(java.io.InputStream in) throws java.io.IOException {}
    public void clearWallpaper() throws java.io.IOException {}
}

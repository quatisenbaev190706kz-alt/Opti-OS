package android.content;

import android.Manifest;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;

public abstract class Context {
    public static final int MODE_PRIVATE = 0;
    public static final String LAYOUT_INFLATER_SERVICE = "layout_inflater";
    public static final String WINDOW_SERVICE = "window";
    public static final String VIBRATOR_SERVICE = "vibrator";
    public static final String INPUT_METHOD_SERVICE = "input_method";
    public static final String CONNECTIVITY_SERVICE = "connectivity";

    public abstract Resources getResources();
    public abstract String getPackageName();
    public abstract Context getApplicationContext();
    public abstract Object getSystemService(String name);
    public abstract SharedPreferences getSharedPreferences(String name, int mode);
    public abstract void startActivity(Intent i);

    @SuppressWarnings("unchecked")
    public final <T> T getSystemService(Class<T> c) {
        String n = c.getName();
        return (T) (n.equals("android.net.ConnectivityManager") ? getSystemService(CONNECTIVITY_SERVICE)
            : n.equals("android.os.Vibrator") ? getSystemService(VIBRATOR_SERVICE)
            : n.equals("android.view.inputmethod.InputMethodManager") ? getSystemService(INPUT_METHOD_SERVICE)
            : n.equals("android.view.LayoutInflater") ? getSystemService(LAYOUT_INFLATER_SERVICE)
            : n.equals("android.view.WindowManager") ? getSystemService(WINDOW_SERVICE) : null);
    }

    /** Granted is what the manifest asks for and the system has at all. */
    public int checkSelfPermission(String name) {
        boolean has = name.equals(Manifest.permission.INTERNET) || name.equals(Manifest.permission.ACCESS_NETWORK_STATE)
            || name.equals(Manifest.permission.VIBRATE);
        return has && opti.Native.asksFor(name) ? PackageManager.PERMISSION_GRANTED : PackageManager.PERMISSION_DENIED;
    }

    public int checkPermission(String name, int pid, int uid) {
        return checkSelfPermission(name);
    }

    public int checkCallingOrSelfPermission(String name) {
        return checkSelfPermission(name);
    }

    public final String getString(int id) {
        return getResources().getString(id);
    }

    public final String getString(int id, Object... args) {
        return getResources().getString(id, args);
    }

    public final CharSequence getText(int id) {
        return getResources().getString(id);
    }

    public final int getColor(int id) {
        return getResources().getColor(id);
    }

    public final Drawable getDrawable(int id) {
        return getResources().getDrawable(id);
    }
}

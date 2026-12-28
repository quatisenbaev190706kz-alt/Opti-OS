package opti;

import android.app.ActivityManager;
import android.app.AlarmManager;
import android.app.KeyguardManager;
import android.app.NotificationManager;
import android.app.SearchManager;
import android.app.UiModeManager;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.Display;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;

/** What getSystemService hands out. */
final class Services {
    /** Class and name in turn. */
    private static final String[] NAMES = {
        "android.view.LayoutInflater", "layout_inflater", "android.view.WindowManager", "window", "android.os.Vibrator", "vibrator",
        "android.view.inputmethod.InputMethodManager", "input_method", "android.net.ConnectivityManager", "connectivity", "android.app.ActivityManager", "activity",
        "android.app.AlarmManager", "alarm", "android.app.NotificationManager", "notification", "android.content.ClipboardManager", "clipboard", "android.text.ClipboardManager", "clipboard",
        "android.os.PowerManager", "power", "android.media.AudioManager", "audio", "android.hardware.SensorManager", "sensor", "android.location.LocationManager", "location",
        "android.telephony.TelephonyManager", "phone", "android.net.wifi.WifiManager", "wifi", "android.view.accessibility.AccessibilityManager", "accessibility",
        "android.app.KeyguardManager", "keyguard", "android.app.SearchManager", "search", "android.app.UiModeManager", "uimode", "android.os.BatteryManager", "batterymanager",
        "android.hardware.display.DisplayManager", "display", "android.app.job.JobScheduler", "jobscheduler", "android.os.UserManager", "user"};

    private Services() {}

    static String name(String cls) {
        for (int i = 0; i < NAMES.length; i += 2) if (NAMES[i].equals(cls)) return NAMES[i + 1];
        return null;
    }

    /** Null for what this system does not have. */
    static Object get(Context c, String name) {
        switch (name) {
            case "layout_inflater": return LayoutInflater.from(c);
            case "window": return new Windows();
            case "vibrator": return new android.os.Vibrator();
            case "input_method": return new android.view.inputmethod.InputMethodManager();
            case "connectivity": return new android.net.ConnectivityManager();
            case "activity": return new ActivityManager();
            case "alarm": return new AlarmManager();
            case "notification": return NotificationManager.opti$get();
            case "clipboard": return ClipboardManager.opti$get();
            case "power": return new android.os.PowerManager();
            case "audio": return new android.media.AudioManager();
            case "sensor": return new android.hardware.SensorManager();
            case "location": return new android.location.LocationManager();
            case "phone": return new android.telephony.TelephonyManager();
            case "wifi": return new android.net.wifi.WifiManager();
            case "accessibility": return new android.view.accessibility.AccessibilityManager();
            case "keyguard": return new KeyguardManager();
            case "search": return new SearchManager();
            case "uimode": return new UiModeManager();
            case "batterymanager": return new android.os.BatteryManager();
            case "display": return new android.hardware.display.DisplayManager();
            case "jobscheduler": return new android.app.job.JobScheduler();
            case "user": return new android.os.UserManager();
        }
        return null;
    }

    private static class Windows implements WindowManager {
        public Display getDefaultDisplay() {
            return new Display();
        }

        /** Above whatever the app shows. */
        public void addView(View v, ViewGroup.LayoutParams p) {
            Layer l = new Layer(v, (WindowManager.LayoutParams) p);
            v.setLayoutParams(p);
            Host.open(l);
        }

        public void updateViewLayout(View v, ViewGroup.LayoutParams p) {
            Layer l = Host.layer(v);
            if (l == null) throw new IllegalArgumentException("View=" + v + " not attached to window manager");
            l.params = (WindowManager.LayoutParams) p;
            v.setLayoutParams(p);
        }

        public void removeView(View v) {
            Layer l = Host.layer(v);
            if (l == null) throw new IllegalArgumentException("View=" + v + " not attached to window manager");
            Host.close(l);
        }

        public void removeViewImmediate(View v) {
            removeView(v);
        }
    }
}

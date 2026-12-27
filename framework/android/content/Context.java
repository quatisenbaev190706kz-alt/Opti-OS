package android.content;

import android.content.res.Resources;
import android.graphics.drawable.Drawable;

public abstract class Context {
    public static final int MODE_PRIVATE = 0;
    public static final String LAYOUT_INFLATER_SERVICE = "layout_inflater";
    public static final String WINDOW_SERVICE = "window";
    public static final String VIBRATOR_SERVICE = "vibrator";
    public static final String INPUT_METHOD_SERVICE = "input_method";

    public abstract Resources getResources();
    public abstract String getPackageName();
    public abstract Context getApplicationContext();
    public abstract Object getSystemService(String name);
    public abstract SharedPreferences getSharedPreferences(String name, int mode);
    public abstract void startActivity(Intent i);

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

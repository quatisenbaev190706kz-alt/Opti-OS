package android.view;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.Configuration;
import android.content.res.Resources;

/** A context with a theme of its own: that of the one below with another style over it. */
public class ContextThemeWrapper extends ContextWrapper {
    private int style;
    private Resources.Theme theme;

    public ContextThemeWrapper() {
        super(null);
    }

    public ContextThemeWrapper(Context base, int theme) {
        super(base);
        style = theme;
    }

    public ContextThemeWrapper(Context base, Resources.Theme t) {
        super(base);
        theme = t;
    }

    public void setTheme(int id) {
        if (style == id) return;
        style = id;
        if (theme != null) onApplyThemeResource(theme, id, false);
    }

    public int getThemeResId() {
        return style;
    }

    public Resources.Theme getTheme() {
        if (theme != null) return theme;
        theme = getResources().newTheme();
        if (getBaseContext() != null) {
            Resources.Theme below = getBaseContext().getTheme();
            if (below != null) theme.setTo(below);
        }
        onApplyThemeResource(theme, style, true);
        return theme;
    }

    protected void onApplyThemeResource(Resources.Theme t, int id, boolean first) {
        t.applyStyle(id, true);
    }

    public void applyOverrideConfiguration(Configuration c) {}

    public Object getSystemService(String name) {
        return name.equals(LAYOUT_INFLATER_SERVICE) ? LayoutInflater.from(this) : super.getSystemService(name);
    }
}

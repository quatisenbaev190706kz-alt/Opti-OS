package opti;

/** For the classes outside of this package. */
public final class Themes {
    private Themes() {}

    /** The one for an application that names none. */
    public static int standard() {
        return Host.defaultTheme(Packages.app().theme);
    }

    /** What a dialog looks like above this context; a theme of the application or one of ours. */
    public static int dialog(android.content.Context c, int attr) {
        String v = Native.themeAttr(c.getTheme().opti$id(), attr);
        int id = v == null ? 0 : Attrs.source(v);
        return id != 0 ? id : Theme.of(c).light ? android.R.style.Theme_DeviceDefault_Light_Dialog : android.R.style.Theme_DeviceDefault_Dialog;
    }
}

package opti;

/** For the classes outside of this package. */
public final class Themes {
    private Themes() {}

    /** The one for an application that names none. */
    public static int standard() {
        return Host.defaultTheme(Packages.app().theme);
    }
}

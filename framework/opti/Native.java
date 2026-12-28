package opti;

/** The bridge to the system; implemented in crates/dexvm/src/native.rs. Units are pixels. */
public final class Native {
    private Native() {}

    // Text styles.
    public static final int REGULAR = 0, BOLD = 1, LIGHT = 2, MONO = 3;

    public static native void log(String s);

    // --- threads; times are System.nanoTime() / 1000000 ---
    public static native void sleepUntil(long ms) throws InterruptedException;
    /** Object.wait until then; 0 = for ever. */
    public static native void wait(Object o, long ms) throws InterruptedException;
    public static native boolean holdsLock(Object o);
    /** From another thread: the main one has something to do. */
    public static native void wake();
    /** Writes the exception to the log and ends the app. */
    public static native void crash(Throwable e);

    // --- bytes ---
    /** The numbers of the encodings are in java.nio.charset.Charset. */
    public static native String decode(byte[] b, int off, int len, int charset);
    public static native byte[] encode(String s, int charset);
    public static native int crc32(int crc, byte[] b, int off, int len);
    /** To standard output, for opti.Get. */
    public static native void write(byte[] b, int off, int len);

    // --- what the device is like ---
    public static native float density();
    public static native boolean dark();
    public static native String language();
    /** minutes east of Greenwich, from the settings */
    public static native int utcOffset();
    /** Whether the manifest has uses-permission for it. */
    public static native boolean asksFor(String permission);

    // --- drawing into the current frame ---
    public static native void clip(float l, float t, float r, float b);
    public static native void rect(float l, float t, float r, float b, float radius, int color);
    public static native void line(float x0, float y0, float x1, float y1, float w, int color);
    /** Angles in radians, clockwise from 12 o'clock; w is the width of the ring. */
    public static native void arc(float cx, float cy, float r, float w, float a0, float a1, int color);
    /** y is the baseline. */
    public static native void text(String s, float x, float y, float size, int style, int color);
    /** Closed outlines: points x, y, x, y… and how many points each outline has. */
    public static native void fill(float[] points, int[] counts, int color);
    public static native float textWidth(String s, float size, int style);
    /** Start and end offsets of every line. */
    public static native int[] wrap(String s, float size, int style, float width);

    /** Text at any angle; the matrix (a, b, c, d, e, f) takes it from its own space to the screen. */
    public static native void turnedText(String s, float[] matrix, float size, int style, int color);
    /** The width of every char. */
    public static native float[] advances(String s, float size, int style);

    // --- pictures; the pixels belong to a Bitmap and are ARGB ---
    public static native void bitmapNew(Object b, int w, int h, int color);
    /**
     * Width, height, kind (1 PNG, 2 JPEG, 3 WebP, 4 GIF), and for a 9-patch its
     * padding (l, r, t, b), how many numbers say where it stretches in x, those
     * for x and those for y. Only that if b is null; null if it is no picture.
     */
    public static native int[] bitmapDecode(Object b, byte[] data, int off, int len, int sample);
    /** 0 JPEG, 1 PNG, 2 WebP */
    public static native byte[] bitmapEncode(Object b, int format, int quality);
    public static native void bitmapGet(Object b, int[] out, int off, int stride, int x, int y, int w, int h);
    public static native void bitmapSet(Object b, int[] in, int off, int stride, int x, int y, int w, int h);
    public static native void bitmapErase(Object b, int color);
    public static native void bitmapFree(Object b);
    /** Draws into a bitmap from now on, or with null into the frame. */
    public static native void target(Object b);
    public static native void image(Object b, float l, float t, float r, float bottom, float[] matrix, int alpha);
    /**
     * How to colour what is drawn until plain(): kind 0 by its colour, 1 linear,
     * 2 radial, 3 sweep gradient, 4 with a bitmap; the matrix leads from the
     * screen to the space of that. Modes are numbered as in PorterDuff.Mode;
     * filterMode is -1 for none.
     */
    public static native void shade(int kind, float[] matrix, int[] colors, float[] at, Object bitmap, int tileX, int tileY, int mode, int filterMode, int filterColor, float[] filterMatrix, float blur);
    public static native void plain();
    /** What is drawn shows only inside these outlines (see fill); null ends that. */
    public static native void clipPath(float[] points, int[] counts);
    /** Collects what is drawn until unlayer, which then draws it at once. */
    public static native void layer();
    public static native void unlayer(int alpha);
    /** Dots per inch a file resource is made for, 0xffff for any. */
    public static native int fileDensity(int id);

    // --- the window ---
    public static native void toast(String s);
    public static native void finish();
    public static native void keyboard(boolean on);

    // --- the APK ---
    public static native String packageName();
    /** The class of the application object, or null for the standard one. */
    public static native String application();
    /**
     * A type letter, the resource the value comes from if any, a colon, the
     * value: s text, r id (files too), d pixels, f float, p fraction, b 0 or 1,
     * c argb, a attribute, i int. Null if there is none.
     */
    public static native String resource(int id);
    /** Items of an array or plurals: index or quantity, value, and so on; null if there is none. */
    public static native String[] array(int id);
    /** "<", name, attribute count, then name, id and value of each, children, ">"; or null. */
    public static native String[] xml(int id, int theme);
    /** The same for the manifest. */
    public static native String[] manifest();
    /** Another theme with a style over it (force) or under it; 0 is the empty theme. */
    public static native int theme(int base, int style, boolean force);
    public static native String themeAttr(int theme, int attr);
    /** Name, id and value of what the style in a theme's attribute says, or else the given style; or null. */
    public static native String[] styled(int theme, int attr, int style);
    /** The theme the manifest gives the application, or this system's. */
    public static native int appTheme();
    /** "type/name", or null. */
    public static native String resourceName(int id);
    public static native int resourceId(String name, String type);
    /** The path of a file resource, or null. */
    public static native String file(int id);
    /** Tag, start and end of the marked up parts of a string from the resources; or null. */
    public static native String[] spans(String text);
    public static native byte[] zipRead(String path);
    public static native String[] zipList(String dir);

    // --- the app's private directory ---
    public static native String readFile(String name);
    public static native boolean writeFile(String name, String text);

    // --- the little reflection the framework needs ---
    public static native Object[] enumValues(Class<?> type);
    /** new T(context, attrs), or new T(context) if there is no such constructor. */
    public static native Object create(Class<?> type, Object context, Object attrs);

    // --- notifications ---
    public static native void notify(int id, String title, String text);
    public static native void unnotify(int id);

    // --- SQLite; what is long is a pointer ---
    public static native long sqlOpen(String path, boolean readOnly, boolean create);
    public static native void sqlClose(long db);
    public static native long sqlPrepare(long db, String sql);
    public static native int sqlParameters(long statement);
    public static native void sqlReset(long statement);
    /** Null, a Long, a Double, a String or a byte[]; the first is 1. */
    public static native void sqlBind(long statement, int i, Object v);
    /** Whether there is another row. */
    public static native boolean sqlStep(long statement);
    public static native Object sqlValue(long statement, int column);
    public static native boolean sqlReadOnly(long statement);
    public static native void sqlFinalize(long statement);
    public static native int sqlChanges(long db);
    public static native long sqlLastId(long db);
    public static native String[] sqlColumns(long statement);
    /** The values of so many rows, then how many rows there are, if that was asked. */
    public static native Object[] sqlRows(long statement, int from, int most, boolean count);
}

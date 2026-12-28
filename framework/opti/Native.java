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

    // --- the window ---
    public static native void toast(String s);
    public static native void finish();
    public static native void keyboard(boolean on);

    // --- the APK ---
    public static native String packageName();
    /** The class of the application object, or null for the standard one. */
    public static native String application();
    /** "s:text", "r:id", "d:pixels", "f:float", "b:0 or 1", "c:argb", "i:int", or null. */
    public static native String resource(int id);
    /** Items of an array or plurals: index or quantity, value, and so on; null if there is none. */
    public static native String[] array(int id);
    /** "<", name, attribute count, then name and value of each, children, ">"; or null. */
    public static native String[] xml(int id);

    // --- the app's private directory ---
    public static native String readFile(String name);
    public static native boolean writeFile(String name, String text);

    // --- the little reflection the framework needs ---
    public static native Object[] enumValues(Class<?> type);
    /** new T(context, attrs), or new T(context) if there is no such constructor. */
    public static native Object create(Class<?> type, Object context, Object attrs);
    /** target.name(view), for android:onClick. */
    public static native void click(Object target, String name, Object view);
}

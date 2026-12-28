package android.graphics;

/** The first picture of an animation. */
public class Movie {
    private final Bitmap b;

    private Movie(Bitmap b) {
        this.b = b;
    }

    public static Movie decodeStream(java.io.InputStream in) {
        return new Movie(BitmapFactory.decodeStream(in));
    }

    public static Movie decodeByteArray(byte[] v, int off, int len) {
        return new Movie(BitmapFactory.decodeByteArray(v, off, len));
    }

    public int width() {
        return b == null ? 0 : b.getWidth();
    }

    public int height() {
        return b == null ? 0 : b.getHeight();
    }

    public boolean isOpaque() {
        return false;
    }

    public int duration() {
        return 0;
    }

    public boolean setTime(int ms) {
        return false;
    }

    public void draw(Canvas c, float x, float y) {
        draw(c, x, y, null);
    }

    public void draw(Canvas c, float x, float y, Paint p) {
        if (b != null) c.drawBitmap(b, x, y, p);
    }
}

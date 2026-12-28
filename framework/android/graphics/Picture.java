package android.graphics;

/** Drawn once into a bitmap and shown from there. */
public class Picture {
    private Bitmap bitmap;

    public Picture() {}

    public Picture(Picture p) {
        bitmap = p.bitmap;
    }

    public Canvas beginRecording(int w, int h) {
        bitmap = Bitmap.createBitmap(Math.max(1, w), Math.max(1, h), Bitmap.Config.ARGB_8888);
        return new Canvas(bitmap);
    }

    public void endRecording() {}

    public int getWidth() {
        return bitmap == null ? 0 : bitmap.getWidth();
    }

    public int getHeight() {
        return bitmap == null ? 0 : bitmap.getHeight();
    }

    public void draw(Canvas c) {
        if (bitmap != null) c.drawBitmap(bitmap, 0, 0, null);
    }
}

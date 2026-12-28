package android.graphics;

public class NinePatch {
    private final Bitmap b;
    private Paint paint;

    public NinePatch(Bitmap b, byte[] chunk) {
        this(b, chunk, null);
    }

    public NinePatch(Bitmap b, byte[] chunk, String name) {
        this.b = b;
    }

    public static boolean isNinePatchChunk(byte[] c) {
        return c != null && c.length > 0 && c[0] == 1;
    }

    public void setPaint(Paint p) {
        paint = p;
    }

    public int getWidth() {
        return b.getWidth();
    }

    public int getHeight() {
        return b.getHeight();
    }

    public final boolean hasAlpha() {
        return b.hasAlpha();
    }

    public void draw(Canvas c, RectF r) {
        draw(c, r, paint);
    }

    public void draw(Canvas c, Rect r) {
        draw(c, new RectF(r), paint);
    }

    public void draw(Canvas c, Rect r, Paint p) {
        draw(c, new RectF(r), p);
    }

    public void draw(Canvas c, RectF r, Paint p) {
        opti$draw(c, r, p, 1);
    }

    /** by: how much larger than in the file the parts that do not stretch are. */
    public void opti$draw(Canvas c, RectF r, Paint p, float by) {
        int[] n = b.opti$nine();
        if (n == null) {
            c.drawBitmap(b, null, r, p);
            return;
        }
        int nx = n[4];
        float[][] xs = cuts(n, 5, nx, b.getWidth(), r.left, r.width(), by), ys = cuts(n, 5 + nx, n.length - 5 - nx, b.getHeight(), r.top, r.height(), by);
        for (int i = 0; i + 1 < ys[0].length; i++) {
            for (int j = 0; j + 1 < xs[0].length; j++) {
                Rect from = new Rect((int) xs[0][j], (int) ys[0][i], (int) xs[0][j + 1], (int) ys[0][i + 1]);
                RectF to = new RectF(xs[1][j], ys[1][i], xs[1][j + 1], ys[1][i + 1]);
                if (!from.isEmpty() && !to.isEmpty()) c.drawBitmap(b, from, to, p);
            }
        }
    }

    /** Where the parts begin in the bitmap and in the target. */
    private static float[][] cuts(int[] n, int at, int count, int size, float start, float room, float by) {
        float[] from = new float[count + 2], to = new float[count + 2];
        float stretch = 0;
        for (int i = 0; i < count; i++) {
            from[i + 1] = n[at + i];
            if (i % 2 == 1) stretch += n[at + i] - n[at + i - 1];
        }
        from[count + 1] = size;
        float fixed = (size - stretch) * by, grow = stretch == 0 ? 0 : Math.max(0, room - fixed) / stretch;
        // Too little room even for the fixed parts: they shrink.
        if (room < fixed || stretch == 0) by *= fixed == 0 ? 1 : room / fixed;
        to[0] = start;
        for (int i = 1; i < to.length; i++) to[i] = Math.round(to[i - 1] + (from[i] - from[i - 1]) * (i % 2 == 0 ? grow : by));
        to[count + 1] = start + room;
        return new float[][] {from, to};
    }
}

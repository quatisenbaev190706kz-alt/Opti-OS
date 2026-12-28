package android.graphics;

import android.os.Parcel;
import android.os.Parcelable;
import android.util.DisplayMetrics;
import java.io.IOException;
import java.io.OutputStream;
import opti.Native;

/** The pixels live in crates/dexvm/src/images.rs and go with this object. */
public final class Bitmap implements Parcelable {
    public static final int DENSITY_NONE = 0;

    public enum Config {
        ALPHA_8(1), RGB_565(2), ARGB_4444(2), ARGB_8888(4), RGBA_F16(8), HARDWARE(4);

        final int bytes;

        Config(int n) {
            bytes = n;
        }
    }

    public enum CompressFormat { JPEG, PNG, WEBP, WEBP_LOSSY, WEBP_LOSSLESS }

    public static final Parcelable.Creator<Bitmap> CREATOR = new Parcelable.Creator<Bitmap>() {
        public Bitmap createFromParcel(Parcel p) {
            return (Bitmap) p.readValue(null);
        }

        public Bitmap[] newArray(int n) {
            return new Bitmap[n];
        }
    };

    private static int ids;

    int width, height, density = Math.round(160 * Native.density());
    private Config config = Config.ARGB_8888;
    private boolean recycled, alpha = true;
    boolean mutable = true;
    private int generation = ++ids;
    /** What BitmapFactory found in a 9-patch. */
    int[] nine;

    Bitmap() {}

    private Bitmap(int w, int h, Config c, int color) {
        if (w <= 0 || h <= 0) throw new IllegalArgumentException("width and height must be > 0");
        Native.bitmapNew(this, w, h, color);
        width = w;
        height = h;
        config = c == null ? Config.ARGB_8888 : c;
        alpha = config != Config.RGB_565;
    }

    public static Bitmap createBitmap(int w, int h, Config c) {
        return new Bitmap(w, h, c, c == Config.RGB_565 ? 0xff000000 : 0);
    }

    public static Bitmap createBitmap(int w, int h, Config c, boolean alpha) {
        Bitmap b = createBitmap(w, h, c);
        b.alpha &= alpha;
        return b;
    }

    public static Bitmap createBitmap(DisplayMetrics m, int w, int h, Config c) {
        Bitmap b = createBitmap(w, h, c);
        b.density = m.densityDpi;
        return b;
    }

    public static Bitmap createBitmap(int[] colors, int off, int stride, int w, int h, Config c) {
        Bitmap b = createBitmap(w, h, c);
        b.setPixels(colors, off, stride, 0, 0, w, h);
        b.mutable = false;
        return b;
    }

    public static Bitmap createBitmap(int[] colors, int w, int h, Config c) {
        return createBitmap(colors, 0, w, w, h, c);
    }

    public static Bitmap createBitmap(DisplayMetrics m, int[] colors, int w, int h, Config c) {
        return createBitmap(colors, w, h, c);
    }

    public static Bitmap createBitmap(Bitmap b) {
        return createBitmap(b, 0, 0, b.width, b.height);
    }

    public static Bitmap createBitmap(Bitmap b, int x, int y, int w, int h) {
        return createBitmap(b, x, y, w, h, null, false);
    }

    public static Bitmap createBitmap(Bitmap b, int x, int y, int w, int h, Matrix m, boolean filter) {
        b.check("createBitmap");
        if (x < 0 || y < 0 || w <= 0 || h <= 0 || x + w > b.width || y + h > b.height) throw new IllegalArgumentException("x + width must be <= bitmap.width()");
        boolean same = m == null || m.isIdentity();
        if (same && !b.mutable && x == 0 && y == 0 && w == b.width && h == b.height) return b;
        RectF r = new RectF(0, 0, w, h);
        if (!same) m.mapRect(r);
        Bitmap out = createBitmap(Math.max(1, Math.round(r.width())), Math.max(1, Math.round(r.height())), b.config);
        out.density = b.density;
        out.alpha = b.alpha || !same && !m.rectStaysRect();
        Canvas c = new Canvas(out);
        c.translate(-r.left, -r.top);
        if (!same) c.concat(m);
        c.drawBitmap(b, new Rect(x, y, x + w, y + h), new RectF(0, 0, w, h), null);
        return out;
    }

    public static Bitmap createScaledBitmap(Bitmap b, int w, int h, boolean filter) {
        if (w == b.width && h == b.height && !b.mutable) return b;
        Bitmap out = createBitmap(w, h, b.config);
        out.density = b.density;
        out.alpha = b.alpha;
        new Canvas(out).drawBitmap(b, null, new Rect(0, 0, w, h), null);
        return out;
    }

    private void check(String what) {
        if (recycled) throw new IllegalStateException("Can't call " + what + "() on a recycled bitmap");
    }

    private void changing() {
        if (!mutable) throw new IllegalStateException();
        generation = ++ids;
    }

    public Bitmap copy(Config c, boolean mutable) {
        check("copy");
        Bitmap b = createBitmap(width, height, c);
        int[] v = new int[width * height];
        getPixels(v, 0, width, 0, 0, width, height);
        b.setPixels(v, 0, width, 0, 0, width, height);
        b.density = density;
        b.alpha = alpha && b.alpha;
        b.mutable = mutable;
        return b;
    }

    public Bitmap extractAlpha() {
        return extractAlpha(null, null);
    }

    public Bitmap extractAlpha(Paint p, int[] offset) {
        Bitmap b = createBitmap(width, height, Config.ALPHA_8);
        int[] v = new int[width * height];
        getPixels(v, 0, width, 0, 0, width, height);
        for (int i = 0; i < v.length; i++) v[i] &= 0xff000000;
        b.setPixels(v, 0, width, 0, 0, width, height);
        if (offset != null) offset[0] = offset[1] = 0;
        return b;
    }

    public final int getWidth() {
        return width;
    }

    public final int getHeight() {
        return height;
    }

    public int getScaledWidth(int target) {
        return density == 0 || target == 0 ? width : (width * target + density / 2) / density;
    }

    public int getScaledHeight(int target) {
        return density == 0 || target == 0 ? height : (height * target + density / 2) / density;
    }

    public int getScaledWidth(DisplayMetrics m) {
        return getScaledWidth(m.densityDpi);
    }

    public int getScaledHeight(DisplayMetrics m) {
        return getScaledHeight(m.densityDpi);
    }

    public int getScaledWidth(Canvas c) {
        return getScaledWidth(c.getDensity());
    }

    public int getScaledHeight(Canvas c) {
        return getScaledHeight(c.getDensity());
    }

    public int getDensity() {
        return density;
    }

    public void setDensity(int d) {
        density = d;
    }

    public final Config getConfig() {
        return config;
    }

    public void setConfig(Config c) {
        config = c;
    }

    public final boolean isMutable() {
        return mutable;
    }

    public final boolean hasAlpha() {
        return alpha;
    }

    public void setHasAlpha(boolean on) {
        alpha = on;
    }

    public final boolean isPremultiplied() {
        return true;
    }

    public final void setPremultiplied(boolean on) {}

    public final boolean hasMipMap() {
        return false;
    }

    public final void setHasMipMap(boolean on) {}

    public final int getRowBytes() {
        return width * config.bytes;
    }

    public final int getByteCount() {
        return getRowBytes() * height;
    }

    public final int getAllocationByteCount() {
        return getByteCount();
    }

    public int getGenerationId() {
        return generation;
    }

    public void reconfigure(int w, int h, Config c) {
        changing();
        Native.bitmapNew(this, w, h, 0);
        width = w;
        height = h;
        config = c;
    }

    public int getPixel(int x, int y) {
        check("getPixel");
        int[] v = new int[1];
        Native.bitmapGet(this, v, 0, 1, x, y, 1, 1);
        return v[0];
    }

    public void getPixels(int[] v, int off, int stride, int x, int y, int w, int h) {
        check("getPixels");
        Native.bitmapGet(this, v, off, stride, x, y, w, h);
    }

    public void setPixel(int x, int y, int c) {
        check("setPixel");
        changing();
        Native.bitmapSet(this, new int[] {alpha ? c : c | 0xff000000}, 0, 1, x, y, 1, 1);
    }

    public void setPixels(int[] v, int off, int stride, int x, int y, int w, int h) {
        check("setPixels");
        changing();
        if (!alpha) {
            v = v.clone();
            for (int i = 0; i < v.length; i++) v[i] |= 0xff000000;
        }
        Native.bitmapSet(this, v, off, stride, x, y, w, h);
    }

    public void eraseColor(int c) {
        check("eraseColor");
        changing();
        Native.bitmapErase(this, alpha ? c : c | 0xff000000);
    }

    public void copyPixelsToBuffer(java.nio.Buffer b) {
        int[] v = new int[width * height];
        getPixels(v, 0, width, 0, 0, width, height);
        for (int p : v) {
            if (b instanceof java.nio.IntBuffer) {
                ((java.nio.IntBuffer) b).put(p & 0xff00ff00 | (p & 255) << 16 | p >> 16 & 255);
            } else if (b instanceof java.nio.ShortBuffer) {
                ((java.nio.ShortBuffer) b).put((short) (p >> 8 & 0xf800 | p >> 5 & 0x7e0 | p >> 3 & 31));
            } else {
                java.nio.ByteBuffer o = (java.nio.ByteBuffer) b;
                if (config == Config.ALPHA_8) {
                    o.put((byte) (p >>> 24));
                } else if (config == Config.RGB_565) {
                    int s = p >> 8 & 0xf800 | p >> 5 & 0x7e0 | p >> 3 & 31;
                    o.put((byte) s).put((byte) (s >> 8));
                } else {
                    o.put((byte) (p >> 16)).put((byte) (p >> 8)).put((byte) p).put((byte) (p >>> 24));
                }
            }
        }
    }

    public void copyPixelsFromBuffer(java.nio.Buffer b) {
        int[] v = new int[width * height];
        for (int i = 0; i < v.length; i++) {
            if (b instanceof java.nio.IntBuffer) {
                int p = ((java.nio.IntBuffer) b).get();
                v[i] = p & 0xff00ff00 | (p & 255) << 16 | p >> 16 & 255;
            } else if (b instanceof java.nio.ShortBuffer) {
                v[i] = from565(((java.nio.ShortBuffer) b).get());
            } else {
                java.nio.ByteBuffer o = (java.nio.ByteBuffer) b;
                if (config == Config.ALPHA_8) v[i] = o.get() << 24;
                else if (config == Config.RGB_565) v[i] = from565(o.get() & 255 | o.get() << 8);
                else v[i] = (o.get() & 255) << 16 | (o.get() & 255) << 8 | o.get() & 255 | o.get() << 24;
            }
        }
        setPixels(v, 0, width, 0, 0, width, height);
    }

    private static int from565(int s) {
        return Color.rgb((s >> 11 & 31) * 255 / 31, (s >> 5 & 63) * 255 / 63, (s & 31) * 255 / 31);
    }

    public boolean compress(CompressFormat f, int quality, OutputStream out) {
        check("compress");
        byte[] b = Native.bitmapEncode(this, Math.min(2, f.ordinal()), quality);
        if (b == null) return false;
        try {
            out.write(b);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public boolean sameAs(Bitmap b) {
        if (b == this) return true;
        if (b == null || b.width != width || b.height != height) return false;
        int[] u = new int[width * height], v = new int[width * height];
        getPixels(u, 0, width, 0, 0, width, height);
        b.getPixels(v, 0, width, 0, 0, width, height);
        return java.util.Arrays.equals(u, v);
    }

    public void prepareToDraw() {}

    public byte[] getNinePatchChunk() {
        return nine == null ? null : new byte[] {1};
    }

    /** See opti.Native.bitmapDecode. */
    public int[] opti$nine() {
        return nine;
    }

    public void recycle() {
        if (!recycled) Native.bitmapFree(this);
        recycled = true;
    }

    public final boolean isRecycled() {
        return recycled;
    }

    public int describeContents() {
        return 0;
    }

    public void writeToParcel(Parcel p, int flags) {
        p.writeValue(this);
    }
}

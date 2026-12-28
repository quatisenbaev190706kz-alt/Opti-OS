package android.graphics.drawable;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.view.Gravity;
import java.io.InputStream;

public class BitmapDrawable extends Drawable {
    private Bitmap bitmap;
    private final Paint paint = new Paint();
    private int gravity = Gravity.FILL, density = Math.round(160 * opti.Native.density());
    private Shader.TileMode tileX, tileY;

    public BitmapDrawable() {}

    public BitmapDrawable(Resources r) {}

    public BitmapDrawable(Bitmap b) {
        bitmap = b;
    }

    public BitmapDrawable(Resources r, Bitmap b) {
        bitmap = b;
    }

    public BitmapDrawable(String path) {
        this(BitmapFactory.decodeFile(path));
    }

    public BitmapDrawable(Resources r, String path) {
        this(path);
    }

    public BitmapDrawable(InputStream in) {
        this(BitmapFactory.decodeStream(in));
    }

    public BitmapDrawable(Resources r, InputStream in) {
        this(in);
    }

    public final Bitmap getBitmap() {
        return bitmap;
    }

    public final Paint getPaint() {
        return paint;
    }

    public int getGravity() {
        return gravity;
    }

    public void setGravity(int g) {
        gravity = g;
        invalidateSelf();
    }

    public void setTargetDensity(int d) {
        density = d;
    }

    public void setTargetDensity(android.util.DisplayMetrics m) {
        density = m.densityDpi;
    }

    public void setTargetDensity(Canvas c) {}
    public void setMipMap(boolean on) {}

    public boolean hasMipMap() {
        return false;
    }

    public void setAntiAlias(boolean on) {}

    public boolean hasAntiAlias() {
        return true;
    }

    public Shader.TileMode getTileModeX() {
        return tileX;
    }

    public Shader.TileMode getTileModeY() {
        return tileY;
    }

    public void setTileModeX(Shader.TileMode m) {
        setTileModeXY(m, tileY);
    }

    public void setTileModeY(Shader.TileMode m) {
        setTileModeXY(tileX, m);
    }

    public void setTileModeXY(Shader.TileMode x, Shader.TileMode y) {
        tileX = x;
        tileY = y;
        invalidateSelf();
    }

    public int getIntrinsicWidth() {
        return bitmap == null ? -1 : bitmap.getScaledWidth(density);
    }

    public int getIntrinsicHeight() {
        return bitmap == null ? -1 : bitmap.getScaledHeight(density);
    }

    public void draw(Canvas c) {
        if (bitmap == null) return;
        paint.setColorFilter(opti$filter());
        Rect to = getBounds();
        if (tileX != null || tileY != null) {
            Shader.TileMode x = tileX == null ? Shader.TileMode.CLAMP : tileX, y = tileY == null ? Shader.TileMode.CLAMP : tileY;
            BitmapShader s = new BitmapShader(bitmap, x, y);
            Matrix m = new Matrix();
            m.setScale((float) getIntrinsicWidth() / bitmap.getWidth(), (float) getIntrinsicHeight() / bitmap.getHeight());
            m.postTranslate(to.left, to.top);
            s.setLocalMatrix(m);
            paint.setShader(s);
            c.drawRect(to, paint);
            paint.setShader(null);
            return;
        }
        if (gravity != Gravity.FILL) {
            Rect r = new Rect();
            Gravity.apply(gravity, getIntrinsicWidth(), getIntrinsicHeight(), to, r);
            to = r;
        }
        c.drawBitmap(bitmap, null, to, paint);
    }

    public void setAlpha(int a) {
        paint.setAlpha(a);
        invalidateSelf();
    }

    public int getAlpha() {
        return paint.getAlpha();
    }

    public int getOpacity() {
        return bitmap != null && !bitmap.hasAlpha() && gravity == Gravity.FILL && getAlpha() == 255 ? PixelFormat.OPAQUE : PixelFormat.TRANSLUCENT;
    }

    public ConstantState getConstantState() {
        return new ConstantState() {
            public Drawable newDrawable() {
                BitmapDrawable d = new BitmapDrawable(bitmap);
                d.gravity = gravity;
                d.tileX = tileX;
                d.tileY = tileY;
                d.density = density;
                return d;
            }
        };
    }
}

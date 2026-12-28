package android.graphics;

public class BitmapShader extends Shader {
    public BitmapShader(Bitmap b, TileMode x, TileMode y) {
        kind = 4;
        bitmap = b;
        tileX = x.ordinal();
        tileY = y.ordinal();
    }
}

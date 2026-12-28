package android.graphics;

/** Shows the second one, which mostly carries the picture. */
public class ComposeShader extends Shader {
    public ComposeShader(Shader a, Shader b, Xfermode m) {
        this(a, b, PorterDuff.Mode.SRC_OVER);
    }

    public ComposeShader(Shader a, Shader b, PorterDuff.Mode m) {
        Shader s = m == PorterDuff.Mode.DST_IN || m == PorterDuff.Mode.DST_OVER || m == PorterDuff.Mode.DST ? a : b;
        kind = s.kind;
        colors = s.colors;
        at = s.at;
        bitmap = s.bitmap;
        tileX = s.tileX;
        tileY = s.tileY;
        unit = s.opti$unit();
    }
}

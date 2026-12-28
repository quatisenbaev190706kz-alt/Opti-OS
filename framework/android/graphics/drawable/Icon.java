package android.graphics.drawable;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

public final class Icon implements android.os.Parcelable {
    private Bitmap bitmap;
    private int resource, tint;
    private String path;
    private boolean tinted;

    private Icon() {}

    public static Icon createWithResource(Context c, int id) {
        Icon i = new Icon();
        i.resource = id;
        return i;
    }

    public static Icon createWithResource(String pkg, int id) {
        return createWithResource((Context) null, id);
    }

    public static Icon createWithBitmap(Bitmap b) {
        Icon i = new Icon();
        i.bitmap = b;
        return i;
    }

    public static Icon createWithAdaptiveBitmap(Bitmap b) {
        return createWithBitmap(b);
    }

    public static Icon createWithData(byte[] b, int off, int n) {
        return createWithBitmap(BitmapFactory.decodeByteArray(b, off, n));
    }

    public static Icon createWithFilePath(String path) {
        Icon i = new Icon();
        i.path = path;
        return i;
    }

    public static Icon createWithContentUri(String uri) {
        return createWithFilePath(android.net.Uri.parse(uri).getPath());
    }

    public static Icon createWithContentUri(android.net.Uri uri) {
        return createWithFilePath(uri.getPath());
    }

    public Icon setTint(int c) {
        tint = c;
        tinted = true;
        return this;
    }

    public Drawable loadDrawable(Context c) {
        Drawable d = resource != 0 ? c.getDrawable(resource) : path != null ? Drawable.createFromPath(path) : new BitmapDrawable(c.getResources(), bitmap);
        if (d != null && tinted) d.setTint(tint);
        return d;
    }
}

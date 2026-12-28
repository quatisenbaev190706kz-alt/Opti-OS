package android.graphics.drawable;

import android.graphics.Canvas;
import android.graphics.Picture;

public class PictureDrawable extends Drawable {
    private Picture picture;

    public PictureDrawable(Picture p) {
        picture = p;
    }

    public Picture getPicture() {
        return picture;
    }

    public void setPicture(Picture p) {
        picture = p;
        invalidateSelf();
    }

    public void draw(Canvas c) {
        if (picture == null) return;
        c.save();
        c.clipRect(getBounds());
        c.translate(getBounds().left, getBounds().top);
        c.drawPicture(picture);
        c.restore();
    }

    public int getIntrinsicWidth() {
        return picture == null ? -1 : picture.getWidth();
    }

    public int getIntrinsicHeight() {
        return picture == null ? -1 : picture.getHeight();
    }

    public void setAlpha(int a) {}
}

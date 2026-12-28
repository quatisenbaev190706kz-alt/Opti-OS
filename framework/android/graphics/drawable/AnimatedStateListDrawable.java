package android.graphics.drawable;

/** Without the animations in between. */
public class AnimatedStateListDrawable extends StateListDrawable {
    public void addState(int[] when, Drawable d, int id) {
        addState(when, d);
    }
}

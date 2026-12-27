package android.widget;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.Gravity;
import opti.Attrs;
import opti.Face;
import opti.Theme;

public class Button extends TextView {
    public Button(Context c) {
        this(c, null);
    }

    public Button(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public Button(Context c, AttributeSet set, int style) {
        super(c, set, style);
        Attrs a = set instanceof Attrs ? (Attrs) set : null;
        setClickable(true);
        if (a == null || !a.has("gravity")) setGravity(Gravity.CENTER);
        if (a == null || !a.has("textSize")) setTextSize(15);
        if (a == null || !a.has("background")) {
            Drawable d = new Face(a == null ? Theme.BUTTON : a.color("backgroundTint", Theme.BUTTON));
            int l = getPaddingLeft(), t = getPaddingTop(), r = getPaddingRight(), b = getPaddingBottom();
            setBackground(d);
            if (l + t + r + b == 0) setPadding(Theme.px(16), Theme.px(10), Theme.px(16), Theme.px(10));
            else setPadding(l, t, r, b);
        }
        if (a == null || !a.has("minHeight")) setMinimumHeight(Theme.px(48));
        if (a == null || !a.has("minWidth")) setMinimumWidth(Theme.px(64));
    }
}

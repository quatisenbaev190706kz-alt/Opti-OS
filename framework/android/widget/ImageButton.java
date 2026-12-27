package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import opti.Attrs;
import opti.Theme;

public class ImageButton extends ImageView {
    public ImageButton(Context c) {
        this(c, null);
    }

    public ImageButton(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public ImageButton(Context c, AttributeSet a, int style) {
        super(c, a, style);
        setClickable(true);
        if (a instanceof Attrs && ((Attrs) a).has("background")) return;
        setBackground(new opti.Face(Theme.BUTTON));
        setPadding(Theme.px(12), Theme.px(12), Theme.px(12), Theme.px(12));
    }
}

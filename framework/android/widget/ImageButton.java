package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import opti.Theme;

public class ImageButton extends ImageView {
    public ImageButton(Context c) {
        this(c, null);
    }

    public ImageButton(Context c, AttributeSet a) {
        this(c, a, android.R.attr.imageButtonStyle);
    }

    public ImageButton(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public ImageButton(Context c, AttributeSet a, int attr, int style) {
        super(c, a, attr, style);
        setFocusable(true);
        if (!opti$says("clickable")) setClickable(true);
        if (!opti$says("scaleType")) setScaleType(ScaleType.CENTER);
        opti$standard("opti_button");
        if (!opti$says("background") && !opti$says("padding")) setPadding(Theme.px(12), Theme.px(12), Theme.px(12), Theme.px(12));
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.ImageButton";
    }
}

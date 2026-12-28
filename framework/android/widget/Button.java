package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import opti.Theme;

public class Button extends TextView {
    public Button(Context c) {
        this(c, null);
    }

    public Button(Context c, AttributeSet a) {
        this(c, a, android.R.attr.buttonStyle);
    }

    public Button(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public Button(Context c, AttributeSet a, int attr, int style) {
        super(c, a, attr, style);
        if (!opti$says("clickable")) setClickable(true);
        if (!opti$says("focusable")) setFocusable(true);
        // The buttons with a mark look like plain texts.
        if (this instanceof CompoundButton && !(this instanceof ToggleButton)) return;
        if (!opti$says("gravity")) setGravity(Gravity.CENTER);
        if (!opti$says("textSize") && !opti$says("textAppearance")) setTextSize(15);
        opti$standard("opti_button");
        if (!opti$says("minHeight")) setMinHeight(Theme.px(48));
        if (!opti$says("minWidth")) setMinWidth(Theme.px(64));
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.Button";
    }
}

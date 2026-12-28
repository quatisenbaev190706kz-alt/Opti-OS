package android.widget;

import android.content.Context;
import android.util.AttributeSet;

public class CheckBox extends CompoundButton {
    public CheckBox(Context c) {
        this(c, null);
    }

    public CheckBox(Context c, AttributeSet a) {
        this(c, a, android.R.attr.checkboxStyle);
    }

    public CheckBox(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public CheckBox(Context c, AttributeSet a, int attr, int style) {
        super(c, a, attr, style);
        mark("opti_check");
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.CheckBox";
    }
}

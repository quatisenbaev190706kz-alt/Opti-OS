package android.widget;

import android.content.Context;
import android.util.AttributeSet;

public class RadioButton extends CompoundButton {
    public RadioButton(Context c) {
        this(c, null);
    }

    public RadioButton(Context c, AttributeSet a) {
        this(c, a, android.R.attr.radioButtonStyle);
    }

    public RadioButton(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public RadioButton(Context c, AttributeSet a, int attr, int style) {
        super(c, a, attr, style);
        mark("opti_radio");
    }

    public void toggle() {
        if (!isChecked()) super.toggle();
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.RadioButton";
    }
}

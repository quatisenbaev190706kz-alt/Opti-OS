package android.widget;

import android.content.Context;
import android.text.Editable;
import android.text.Selection;
import android.text.Spannable;
import android.text.TextUtils;
import android.text.method.ArrowKeyMovementMethod;
import android.text.method.MovementMethod;
import android.util.AttributeSet;
import android.view.Gravity;

public class EditText extends TextView {
    public EditText(Context c) {
        this(c, null);
    }

    public EditText(Context c, AttributeSet a) {
        this(c, a, android.R.attr.editTextStyle);
    }

    public EditText(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public EditText(Context c, AttributeSet a, int attr, int style) {
        super(c, a, attr, style);
        opti$standard("opti_edit");
        if (!opti$says("textSize") && !opti$says("textAppearance")) setTextSize(17);
        if (!opti$says("gravity")) setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
    }

    protected boolean getDefaultEditable() {
        return true;
    }

    protected MovementMethod getDefaultMovementMethod() {
        return ArrowKeyMovementMethod.getInstance();
    }

    public Editable getText() {
        CharSequence s = super.getText();
        return s instanceof Editable ? (Editable) s : null;
    }

    public void setText(CharSequence s, BufferType b) {
        super.setText(s, BufferType.EDITABLE);
    }

    private void check(int at) {
        if (at < 0 || at > length()) throw new IndexOutOfBoundsException("setSpan (" + at + " ... " + at + ") ends beyond length " + length());
    }

    public void setSelection(int from, int to) {
        check(from);
        check(to);
        Selection.setSelection((Spannable) super.getText(), from, to);
    }

    public void setSelection(int at) {
        setSelection(at, at);
    }

    public void selectAll() {
        Selection.selectAll((Spannable) super.getText());
    }

    public void extendSelection(int to) {
        check(to);
        Selection.extendSelection((Spannable) super.getText(), to);
    }

    public void setEllipsize(TextUtils.TruncateAt t) {
        if (t == TextUtils.TruncateAt.MARQUEE) throw new IllegalArgumentException("EditText cannot use the ellipsize mode TextUtils.TruncateAt.MARQUEE");
        super.setEllipsize(t);
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.EditText";
    }
}

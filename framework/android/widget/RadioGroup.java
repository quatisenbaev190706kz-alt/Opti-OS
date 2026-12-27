package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import opti.Attrs;

public class RadioGroup extends LinearLayout {
    public interface OnCheckedChangeListener {
        void onCheckedChanged(RadioGroup g, int id);
    }

    private static int next = 1;
    private int checked = -1;
    private OnCheckedChangeListener listener;

    private final CompoundButton.OnCheckedChangeListener follow = new CompoundButton.OnCheckedChangeListener() {
        public void onCheckedChanged(CompoundButton b, boolean on) {
            if (on) pick(b.getId());
        }
    };

    public RadioGroup(Context c) {
        this(c, null);
    }

    public RadioGroup(Context c, AttributeSet a) {
        super(c, a);
        if (!(a instanceof Attrs) || !((Attrs) a).has("orientation")) setOrientation(VERTICAL);
        if (a instanceof Attrs && ((Attrs) a).ref("checkedButton") != 0) checked = ((Attrs) a).ref("checkedButton");
    }

    public void addView(View v, int at, ViewGroup.LayoutParams p) {
        super.addView(v, at, p);
        if (!(v instanceof RadioButton)) return;
        RadioButton b = (RadioButton) v;
        if (b.getId() == NO_ID) b.setId(next++);
        if (b.getId() == checked) b.setChecked(true);
        else if (b.isChecked()) pick(b.getId());
        b.group = follow;
    }

    private void pick(int id) {
        if (id == checked) return;
        checked = id;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v instanceof RadioButton) ((RadioButton) v).setChecked(v.getId() == id);
        }
        if (listener != null) listener.onCheckedChanged(this, id);
    }

    public void check(int id) {
        pick(id);
    }

    public void clearCheck() {
        pick(-1);
    }

    public int getCheckedRadioButtonId() {
        return checked;
    }

    public void setOnCheckedChangeListener(OnCheckedChangeListener l) {
        listener = l;
    }
}

package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

public class RadioGroup extends LinearLayout {
    public interface OnCheckedChangeListener {
        void onCheckedChanged(RadioGroup g, int id);
    }

    public static class LayoutParams extends LinearLayout.LayoutParams {
        public LayoutParams(Context c, AttributeSet a) {
            super(c, a);
        }

        public LayoutParams(int w, int h) {
            super(w, h);
        }

        public LayoutParams(int w, int h, float weight) {
            super(w, h, weight);
        }

        public LayoutParams(ViewGroup.LayoutParams p) {
            super(p);
        }

        public LayoutParams(MarginLayoutParams p) {
            super(p);
        }
    }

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
        super(c, a, android.R.attr.radioButtonStyle);
        if (!opti$says("orientation")) setOrientation(VERTICAL);
        if (opti$says("checkedButton")) checked = opti$attrs.ref("checkedButton");
    }

    public void addView(View v, int at, ViewGroup.LayoutParams p) {
        super.addView(v, at, p);
        if (!(v instanceof RadioButton)) return;
        RadioButton b = (RadioButton) v;
        if (b.getId() == NO_ID) b.setId(View.generateViewId());
        if (b.getId() == checked) b.setChecked(true);
        else if (b.isChecked()) pick(b.getId());
        b.group = follow;
    }

    public LayoutParams generateLayoutParams(AttributeSet a) {
        return new LayoutParams(getContext(), a);
    }

    protected LinearLayout.LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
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

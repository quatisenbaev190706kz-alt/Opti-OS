package android.widget;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.Resources;
import android.database.DataSetObserver;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import opti.Drawables;
import opti.Theme;

public class Spinner extends AbsSpinner implements DialogInterface.OnClickListener {
    public static final int MODE_DIALOG = 0, MODE_DROPDOWN = 1;

    private int mode, gravity = Gravity.LEFT | Gravity.CENTER_VERTICAL, dropWidth, dropX, dropY;
    private CharSequence prompt;
    private Drawable popupBack, arrow;
    private ListPopupWindow popup;
    private AlertDialog dialog;

    public Spinner(Context c) {
        this(c, null);
    }

    public Spinner(Context c, int mode) {
        this(c, null, android.R.attr.spinnerStyle, mode);
    }

    public Spinner(Context c, AttributeSet a) {
        this(c, a, android.R.attr.spinnerStyle);
    }

    public Spinner(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0, -1);
    }

    public Spinner(Context c, AttributeSet a, int attr, int mode) {
        this(c, a, attr, 0, mode);
    }

    public Spinner(Context c, AttributeSet a, int attr, int style, int mode) {
        this(c, a, attr, style, mode, null);
    }

    public Spinner(Context c, AttributeSet a, int attr, int style, int mode, Resources.Theme t) {
        super(c, a, attr, style);
        setClickable(true);
        dropWidth = ViewGroup.LayoutParams.WRAP_CONTENT;
        this.mode = mode;
        if (opti$attrs != null) {
            if (mode < 0) this.mode = opti$attrs.num("spinnerMode", MODE_DROPDOWN);
            prompt = opti$attrs.str("prompt");
            gravity = opti$attrs.num("gravity", gravity);
            if (opti$attrs.num("dropDownWidth", 0) >= 0) dropWidth = opti$attrs.px("dropDownWidth", dropWidth);
            popupBack = Drawables.get(opti$attrs, "popupBackground");
        }
        if (this.mode < 0) this.mode = MODE_DROPDOWN;
        if (!opti$says("background")) {
            arrow = Drawables.stock("arrow_down", Theme.of(c));
            setBackground(Drawables.stock("opti_press_round", Theme.of(c)));
            if (getPaddingRight() < Theme.px(28)) setPadding(getPaddingLeft(), getPaddingTop(), getPaddingRight() + Theme.px(28), getPaddingBottom());
            setMinimumHeight(Theme.px(40));
        }
    }

    public Context getPopupContext() {
        return getContext();
    }

    public void setAdapter(SpinnerAdapter a) {
        super.setAdapter(a);
        if (a != null && a.getViewTypeCount() != 1) throw new IllegalArgumentException("Spinner adapter view type count must be 1");
    }

    public void setOnItemClickListener(OnItemClickListener l) {
        throw new RuntimeException("setOnItemClickListener cannot be used with a spinner.");
    }

    protected void onMeasure(int w, int h) {
        super.onMeasure(w, h);
        if (MeasureSpec.getMode(w) != MeasureSpec.AT_MOST || adapter == null) return;
        // As wide as the widest item, so that it does not jump about.
        int most = 0, any = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        View v = null;
        for (int i = 0; i < Math.min(15, getCount()); i++) {
            v = adapter.getView(i, v, this);
            if (v.getLayoutParams() == null) v.setLayoutParams(generateDefaultLayoutParams());
            v.measure(any, any);
            most = Math.max(most, v.getMeasuredWidth());
        }
        int size = Math.min(MeasureSpec.getSize(w), Math.max(getMeasuredWidth(), most + getPaddingLeft() + getPaddingRight()));
        if (size != getMeasuredWidth()) super.onMeasure(MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY), h);
    }

    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        View v = one();
        if (v == null) return;
        int w = r - l - getPaddingLeft() - getPaddingRight(), h = b - t - getPaddingTop() - getPaddingBottom();
        ViewGroup.LayoutParams p = v.getLayoutParams();
        v.measure(getChildMeasureSpec(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), 0, p.width), getChildMeasureSpec(MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY), 0, p.height));
        int x = getPaddingLeft() + Gravity.place(Gravity.horizontal(gravity), w, v.getMeasuredWidth()), y = getPaddingTop() + (h - v.getMeasuredHeight()) / 2;
        v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
    }

    protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (arrow == null) return;
        int d = Theme.px(24), x = getWidth() - d - Theme.px(2), y = (getHeight() - d) / 2;
        arrow.setBounds(x, y, x + d, y + d);
        arrow.draw(c);
    }

    public int getBaseline() {
        View v = getChildCount() > 0 ? getChildAt(0) : null;
        return v == null || v.getBaseline() < 0 ? -1 : v.getTop() + v.getBaseline();
    }

    /** The items as they look in the open list. */
    static ListAdapter dropDown(final SpinnerAdapter a) {
        return new ListAdapter() {
            public int getCount() {
                return a.getCount();
            }

            public Object getItem(int i) {
                return a.getItem(i);
            }

            public long getItemId(int i) {
                return a.getItemId(i);
            }

            public View getView(int i, View old, ViewGroup parent) {
                return a.getDropDownView(i, old, parent);
            }

            public boolean hasStableIds() {
                return a.hasStableIds();
            }

            public void registerDataSetObserver(DataSetObserver o) {
                a.registerDataSetObserver(o);
            }

            public void unregisterDataSetObserver(DataSetObserver o) {
                a.unregisterDataSetObserver(o);
            }

            public boolean areAllItemsEnabled() {
                return !(a instanceof ListAdapter) || ((ListAdapter) a).areAllItemsEnabled();
            }

            public boolean isEnabled(int i) {
                return !(a instanceof ListAdapter) || ((ListAdapter) a).isEnabled(i);
            }

            public int getItemViewType(int i) {
                return 0;
            }

            public int getViewTypeCount() {
                return 1;
            }

            public boolean isEmpty() {
                return getCount() == 0;
            }
        };
    }

    public boolean performClick() {
        if (super.performClick()) return true;
        if (adapter == null || getCount() == 0) return true;
        if (mode == MODE_DIALOG) {
            AlertDialog.Builder b = new AlertDialog.Builder(getContext());
            if (prompt != null) b.setTitle(prompt);
            dialog = b.setSingleChoiceItems(dropDown(adapter), getSelectedItemPosition(), this).show();
            return true;
        }
        if (popup == null) {
            popup = new ListPopupWindow(getContext());
            popup.setAnchorView(this);
            popup.setModal(true);
            if (popupBack != null) popup.setBackgroundDrawable(popupBack);
        }
        popup.setAdapter(dropDown(adapter));
        popup.setHorizontalOffset(dropX);
        popup.setVerticalOffset(dropY);
        popup.setWidth(dropWidth == ViewGroup.LayoutParams.MATCH_PARENT ? getWidth() : dropWidth);
        popup.setOnItemClickListener(new OnItemClickListener() {
            public void onItemClick(AdapterView<?> l, View v, int i, long id) {
                popup.dismiss();
                setSelection(i);
            }
        });
        popup.show();
        ListView l = popup.getListView();
        l.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
        l.setItemChecked(getSelectedItemPosition(), true);
        if (getSelectedItemPosition() > 5) l.setSelection(getSelectedItemPosition());
        return true;
    }

    public void onClick(DialogInterface d, int i) {
        setSelection(i);
        d.dismiss();
    }

    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (popup != null && popup.isShowing()) popup.dismiss();
        if (dialog != null && dialog.isShowing()) dialog.dismiss();
    }

    public void setEnabled(boolean on) {
        super.setEnabled(on);
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).setEnabled(on);
    }

    public void setPopupBackgroundDrawable(Drawable d) {
        popupBack = d;
    }

    public void setPopupBackgroundResource(int id) {
        popupBack = getContext().getDrawable(id);
    }

    public Drawable getPopupBackground() {
        return popupBack;
    }

    public void setDropDownVerticalOffset(int px) {
        dropY = px;
    }

    public int getDropDownVerticalOffset() {
        return dropY;
    }

    public void setDropDownHorizontalOffset(int px) {
        dropX = px;
    }

    public int getDropDownHorizontalOffset() {
        return dropX;
    }

    public void setDropDownWidth(int px) {
        dropWidth = px;
    }

    public int getDropDownWidth() {
        return dropWidth;
    }

    public void setGravity(int g) {
        gravity = g;
        requestLayout();
    }

    public int getGravity() {
        return gravity;
    }

    public void setPrompt(CharSequence s) {
        prompt = s;
    }

    public void setPromptId(int id) {
        prompt = getContext().getText(id);
    }

    public CharSequence getPrompt() {
        return prompt;
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.Spinner";
    }
}

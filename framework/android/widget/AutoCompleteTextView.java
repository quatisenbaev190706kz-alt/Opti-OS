package android.widget;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.text.Editable;
import android.text.Selection;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.CompletionInfo;
import opti.Drawables;

public class AutoCompleteTextView extends EditText implements Filter.FilterListener {
    public interface Validator {
        boolean isValid(CharSequence s);
        CharSequence fixText(CharSequence s);
    }

    public interface OnDismissListener {
        void onDismiss();
    }

    private ListAdapter adapter;
    private Filter filter;
    private final ListPopupWindow popup;
    private int threshold = 2, anchor;
    /** While a chosen item is put in, which must not open the list again. */
    private boolean busy;
    private CharSequence hint;
    private Validator validator;
    private AdapterView.OnItemClickListener onClick;
    private AdapterView.OnItemSelectedListener onSelect;

    public AutoCompleteTextView(Context c) {
        this(c, null);
    }

    public AutoCompleteTextView(Context c, AttributeSet a) {
        this(c, a, android.R.attr.autoCompleteTextViewStyle);
    }

    public AutoCompleteTextView(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public AutoCompleteTextView(Context c, AttributeSet a, int attr, int style) {
        this(c, a, attr, style, null);
    }

    public AutoCompleteTextView(Context c, AttributeSet a, int attr, int style, Resources.Theme t) {
        super(c, a, attr, style);
        popup = new ListPopupWindow(c);
        popup.setAnchorView(this);
        popup.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> l, View v, int i, long id) {
                take(v, i, id);
            }
        });
        if (opti$attrs != null) {
            threshold = Math.max(1, opti$attrs.num("completionThreshold", 2));
            hint = opti$attrs.str("completionHint");
            anchor = opti$attrs.ref("dropDownAnchor");
            if (opti$attrs.has("dropDownWidth")) popup.setWidth(opti$attrs.px("dropDownWidth", -2));
            if (opti$attrs.has("dropDownHeight")) popup.setHeight(opti$attrs.px("dropDownHeight", -2));
            Drawable d = Drawables.get(opti$attrs, "popupBackground");
            if (d != null) popup.setBackgroundDrawable(d);
        }
        addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int from, int before, int after) {}
            public void onTextChanged(CharSequence s, int from, int before, int now) {}

            public void afterTextChanged(Editable e) {
                look();
            }
        });
    }

    private void look() {
        if (busy || !isAttachedToWindow() || filter == null) return;
        if (enoughToFilter()) performFiltering(getText(), 0);
        else dismissDropDown();
    }

    private void take(View v, int i, long id) {
        Object o = popup.isShowing() || i >= 0 ? adapter.getItem(i) : null;
        if (o == null) return;
        busy = true;
        replaceText(convertSelectionToString(o));
        busy = false;
        dismissDropDown();
        if (onClick != null) onClick.onItemClick(popup.getListView(), v, i, id);
    }

    public ListAdapter getAdapter() {
        return adapter;
    }

    public <T extends ListAdapter & Filterable> void setAdapter(T a) {
        adapter = a;
        filter = a == null ? null : a.getFilter();
        popup.setAdapter(a);
    }

    protected Filter getFilter() {
        return filter;
    }

    protected void performFiltering(CharSequence s, int key) {
        filter.filter(s, this);
    }

    public boolean enoughToFilter() {
        return length() >= threshold;
    }

    public void onFilterComplete(int n) {
        if (n > 0 && enoughToFilter() && isFocused() && isAttachedToWindow()) showDropDown();
        else dismissDropDown();
    }

    protected CharSequence convertSelectionToString(Object o) {
        return filter.convertResultToString(o);
    }

    protected void replaceText(CharSequence s) {
        setText(s);
        Selection.setSelection(getText(), length());
    }

    public void setText(CharSequence s, boolean look) {
        busy = !look;
        setText(s);
        busy = false;
    }

    public void performCompletion() {
        if (popup.isShowing() && adapter.getCount() > 0) take(null, Math.max(0, popup.getSelectedItemPosition()), 0);
    }

    public void onCommitCompletion(CompletionInfo i) {}

    public boolean isPerformingCompletion() {
        return busy;
    }

    public boolean onKeyDown(int code, KeyEvent e) {
        return popup.isShowing() && popup.onKeyDown(code, e) || super.onKeyDown(code, e);
    }

    protected void onFocusChanged(boolean on, int direction, Rect before) {
        super.onFocusChanged(on, direction, before);
        if (on) return;
        performValidation();
        dismissDropDown();
    }

    public void performValidation() {
        if (validator != null && length() > 0 && !validator.isValid(getText())) setText(validator.fixText(getText()));
    }

    public void setValidator(Validator v) {
        validator = v;
    }

    public Validator getValidator() {
        return validator;
    }

    public void showDropDown() {
        View at = anchor == 0 ? null : getRootView().findViewById(anchor);
        popup.setAnchorView(at == null ? this : at);
        // The field keeps the keyboard.
        popup.setModal(false);
        if (popup.getWidth() == ViewGroup.LayoutParams.WRAP_CONTENT) popup.setWidth(Math.max(getWidth(), opti.Theme.px(120)));
        popup.show();
    }

    public void showDropDownAfterLayout() {
        popup.postShow();
    }

    public void dismissDropDown() {
        if (popup.isShowing()) popup.dismiss();
    }

    public boolean isPopupShowing() {
        return popup.isShowing();
    }

    protected void onDetachedFromWindow() {
        dismissDropDown();
        super.onDetachedFromWindow();
    }

    public int getThreshold() {
        return threshold;
    }

    public void setThreshold(int n) {
        threshold = Math.max(1, n);
    }

    public void setCompletionHint(CharSequence s) {
        hint = s;
    }

    public CharSequence getCompletionHint() {
        return hint;
    }

    public int getDropDownWidth() {
        return popup.getWidth();
    }

    public void setDropDownWidth(int w) {
        popup.setWidth(w);
    }

    public int getDropDownHeight() {
        return popup.getHeight();
    }

    public void setDropDownHeight(int h) {
        popup.setHeight(h);
    }

    public int getDropDownAnchor() {
        return anchor;
    }

    public void setDropDownAnchor(int id) {
        anchor = id;
    }

    public Drawable getDropDownBackground() {
        return popup.getBackground();
    }

    public void setDropDownBackgroundDrawable(Drawable d) {
        popup.setBackgroundDrawable(d);
    }

    public void setDropDownBackgroundResource(int id) {
        popup.setBackgroundDrawable(getContext().getDrawable(id));
    }

    public void setDropDownVerticalOffset(int px) {
        popup.setVerticalOffset(px);
    }

    public int getDropDownVerticalOffset() {
        return popup.getVerticalOffset();
    }

    public void setDropDownHorizontalOffset(int px) {
        popup.setHorizontalOffset(px);
    }

    public int getDropDownHorizontalOffset() {
        return popup.getHorizontalOffset();
    }

    public void clearListSelection() {
        popup.clearListSelection();
    }

    public void setListSelection(int i) {
        popup.setSelection(i);
    }

    public int getListSelection() {
        return popup.getSelectedItemPosition();
    }

    public void setOnItemClickListener(AdapterView.OnItemClickListener l) {
        onClick = l;
    }

    public AdapterView.OnItemClickListener getOnItemClickListener() {
        return onClick;
    }

    @Deprecated
    public AdapterView.OnItemClickListener getItemClickListener() {
        return onClick;
    }

    public void setOnItemSelectedListener(AdapterView.OnItemSelectedListener l) {
        onSelect = l;
        popup.setOnItemSelectedListener(l);
    }

    public AdapterView.OnItemSelectedListener getOnItemSelectedListener() {
        return onSelect;
    }

    @Deprecated
    public AdapterView.OnItemSelectedListener getItemSelectedListener() {
        return onSelect;
    }

    public void setOnDismissListener(final OnDismissListener l) {
        popup.setOnDismissListener(l == null ? null : new PopupWindow.OnDismissListener() {
            public void onDismiss() {
                l.onDismiss();
            }
        });
    }
}

package android.widget;

import android.content.Context;
import android.database.DataSetObserver;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

public class ListPopupWindow {
    public static final int POSITION_PROMPT_ABOVE = 0, POSITION_PROMPT_BELOW = 1, MATCH_PARENT = -1, WRAP_CONTENT = -2;
    public static final int INPUT_METHOD_FROM_FOCUSABLE = 0, INPUT_METHOD_NEEDED = 1, INPUT_METHOD_NOT_NEEDED = 2;

    private final Context context;
    private final PopupWindow window;
    private ListView list;
    private ListAdapter adapter;
    private View anchor, prompt;
    private int width = WRAP_CONTENT, height = WRAP_CONTENT, x, y, gravity, promptAt, selected = -1;
    private Drawable selector;
    private AdapterView.OnItemClickListener onClick;
    private AdapterView.OnItemSelectedListener onSelect;
    private final DataSetObserver watcher = new DataSetObserver() {
        public void onChanged() {
            if (isShowing()) show();
        }

        public void onInvalidated() {
            dismiss();
        }
    };

    public ListPopupWindow(Context c) {
        this(c, null, android.R.attr.listPopupWindowStyle, 0);
    }

    public ListPopupWindow(Context c, AttributeSet a) {
        this(c, a, android.R.attr.listPopupWindowStyle, 0);
    }

    public ListPopupWindow(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public ListPopupWindow(Context c, AttributeSet a, int attr, int style) {
        context = c;
        window = new PopupWindow(c, a, attr, style);
        window.setOutsideTouchable(true);
    }

    public void setAdapter(ListAdapter a) {
        if (adapter != null) adapter.unregisterDataSetObserver(watcher);
        adapter = a;
        if (a != null) a.registerDataSetObserver(watcher);
        if (list != null) list.setAdapter(a);
    }

    public void setPromptPosition(int p) {
        promptAt = p;
    }

    public int getPromptPosition() {
        return promptAt;
    }

    public void setPromptView(View v) {
        prompt = v;
    }

    public void setModal(boolean on) {
        window.setFocusable(on);
    }

    public boolean isModal() {
        return window.isFocusable();
    }

    public void setSoftInputMode(int m) {
        window.setSoftInputMode(m);
    }

    public int getSoftInputMode() {
        return window.getSoftInputMode();
    }

    public void setInputMethodMode(int m) {
        window.setInputMethodMode(m);
    }

    public int getInputMethodMode() {
        return window.getInputMethodMode();
    }

    public boolean isInputMethodNotNeeded() {
        return getInputMethodMode() == INPUT_METHOD_NOT_NEEDED;
    }

    public void setListSelector(Drawable d) {
        selector = d;
    }

    public Drawable getBackground() {
        return window.getBackground();
    }

    public void setBackgroundDrawable(Drawable d) {
        window.setBackgroundDrawable(d);
    }

    public void setAnimationStyle(int id) {}

    public int getAnimationStyle() {
        return -1;
    }

    public View getAnchorView() {
        return anchor;
    }

    public void setAnchorView(View v) {
        anchor = v;
    }

    public int getHorizontalOffset() {
        return x;
    }

    public void setHorizontalOffset(int v) {
        x = v;
    }

    public int getVerticalOffset() {
        return y;
    }

    public void setVerticalOffset(int v) {
        y = v;
    }

    public void setDropDownGravity(int g) {
        gravity = g;
    }

    public int getWidth() {
        return width;
    }

    public void setWidth(int w) {
        width = w;
    }

    /** Leaves room for the edges of the background. */
    public void setContentWidth(int w) {
        Rect r = new Rect();
        if (window.getBackground() != null) window.getBackground().getPadding(r);
        width = w + r.left + r.right;
    }

    public int getHeight() {
        return height;
    }

    public void setHeight(int h) {
        height = h;
    }

    public void setOnItemClickListener(AdapterView.OnItemClickListener l) {
        onClick = l;
        if (list != null) list.setOnItemClickListener(l);
    }

    public void setOnItemSelectedListener(AdapterView.OnItemSelectedListener l) {
        onSelect = l;
    }

    public void postShow() {
        anchor.post(new Runnable() {
            public void run() {
                show();
            }
        });
    }

    public void show() {
        if (anchor == null) throw new IllegalStateException("Popup window must have an anchor");
        boolean first = !isShowing();
        if (first) {
            list = new ListView(context);
            if (selector != null) list.setSelector(selector);
            list.setAdapter(adapter);
            list.setFocusable(true);
            list.setOnItemClickListener(onClick);
            if (onSelect != null) list.setOnItemSelectedListener(onSelect);
            View all = list;
            if (prompt != null) {
                LinearLayout box = new LinearLayout(context);
                box.setOrientation(LinearLayout.VERTICAL);
                if (prompt.getParent() != null) ((ViewGroup) prompt.getParent()).removeView(prompt);
                box.addView(list, new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, 1));
                box.addView(prompt, promptAt == POSITION_PROMPT_ABOVE ? 0 : 1, new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
                all = box;
            }
            window.setContentView(all);
        }
        int w = width == WRAP_CONTENT ? Math.max(anchor.getWidth(), opti.Menus.width(list)) : width;
        if (first) {
            window.setWidth(w);
            window.setHeight(height);
            window.showAsDropDown(anchor, x, y, gravity);
            if (selected >= 0) list.setSelection(selected);
        } else {
            window.update(anchor, x, y, w, height);
        }
    }

    public void dismiss() {
        window.dismiss();
        window.setContentView(null);
        list = null;
    }

    public void setOnDismissListener(PopupWindow.OnDismissListener l) {
        window.setOnDismissListener(l);
    }

    public void setSelection(int i) {
        selected = i;
        if (list != null) list.setSelection(i);
    }

    public void clearListSelection() {
        selected = -1;
        if (list != null) list.clearChoices();
    }

    public boolean isShowing() {
        return window.isShowing();
    }

    public boolean performItemClick(int i) {
        if (!isShowing()) return false;
        if (onClick != null) onClick.onItemClick(list, list.getChildAt(i - list.getFirstVisiblePosition()), i, adapter.getItemId(i));
        return true;
    }

    public Object getSelectedItem() {
        return isShowing() ? list.getSelectedItem() : null;
    }

    public int getSelectedItemPosition() {
        return isShowing() ? list.getSelectedItemPosition() : -1;
    }

    public long getSelectedItemId() {
        return isShowing() ? list.getSelectedItemId() : Long.MIN_VALUE;
    }

    public View getSelectedView() {
        return isShowing() ? list.getSelectedView() : null;
    }

    public ListView getListView() {
        return list;
    }

    public boolean onKeyDown(int code, KeyEvent e) {
        return false;
    }

    public boolean onKeyUp(int code, KeyEvent e) {
        return false;
    }

    public boolean onKeyPreIme(int code, KeyEvent e) {
        if (code != KeyEvent.KEYCODE_BACK || !isShowing()) return false;
        dismiss();
        return true;
    }

    /** Opens with a press on a view and lets the finger go on into the list. */
    public View.OnTouchListener createDragToOpenListener(View v) {
        return new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                return false;
            }
        };
    }
}

package android.widget;

import android.content.Context;
import android.content.Intent;
import android.database.DataSetObserver;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Parcelable;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.util.LongSparseArray;
import android.util.SparseBooleanArray;
import android.view.ActionMode;
import android.view.ContextMenu;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import java.util.ArrayList;
import java.util.List;
import opti.Attrs;
import opti.Drag;
import opti.Drawables;
import opti.Theme;

/** Lines of items, of which only those in sight have views. A line of a ListView has one item. */
public abstract class AbsListView extends AdapterView<ListAdapter> implements TextWatcher, ViewTreeObserver.OnGlobalLayoutListener, Filter.FilterListener, ViewTreeObserver.OnTouchModeChangeListener {
    public static final int CHOICE_MODE_NONE = 0, CHOICE_MODE_SINGLE = 1, CHOICE_MODE_MULTIPLE = 2, CHOICE_MODE_MULTIPLE_MODAL = 3;
    public static final int TRANSCRIPT_MODE_DISABLED = 0, TRANSCRIPT_MODE_NORMAL = 1, TRANSCRIPT_MODE_ALWAYS_SCROLL = 2;

    public interface OnScrollListener {
        int SCROLL_STATE_IDLE = 0, SCROLL_STATE_TOUCH_SCROLL = 1, SCROLL_STATE_FLING = 2;

        void onScrollStateChanged(AbsListView v, int state);
        void onScroll(AbsListView v, int first, int n, int all);
    }

    public interface RecyclerListener {
        void onMovedToScrapHeap(View v);
    }

    public interface SelectionBoundsAdjuster {
        void adjustListItemSelectionBounds(Rect r);
    }

    public interface MultiChoiceModeListener extends ActionMode.Callback {
        void onItemCheckedStateChanged(ActionMode m, int i, long id, boolean on);
    }

    public static class LayoutParams extends ViewGroup.LayoutParams {
        int viewType;

        public LayoutParams(Context c, AttributeSet a) {
            super(c, a);
        }

        public LayoutParams(int w, int h) {
            super(w, h);
        }

        public LayoutParams(int w, int h, int type) {
            super(w, h);
            viewType = type;
        }

        public LayoutParams(ViewGroup.LayoutParams p) {
            super(p);
        }
    }

    ListAdapter adapter;
    /** The item at the top left and how far its line is above the edge (zero or less). */
    int first, offset;
    boolean stale;
    private final ArrayList<View> spare = new ArrayList<View>();
    private int pressed = -1;
    private boolean longDone, filterable, bottomUp, onTop, atEnd;
    private Drawable selector;
    private OnScrollListener onScroll;
    private RecyclerListener onRecycle;
    private int transcript, choice, checkedCount, hint;
    private SparseBooleanArray checks;
    private LongSparseArray<Integer> checkedIds;
    private MultiChoiceModeListener onChoice;
    private ActionMode mode;
    private ContextMenu.ContextMenuInfo menuInfo;
    private CharSequence filter;
    private Kept kept;
    private DataSetObserver observer;
    private float downX, downY;

    private final Drag drag = new Drag(true) {
        protected boolean move(int d) {
            return scroll(d);
        }

        protected void onState(int s) {
            if (onScroll != null) onScroll.onScrollStateChanged(AbsListView.this, s);
        }
    };

    private final Runnable longPress = new Runnable() {
        public void run() {
            int i = pressed;
            if (i < 0 || i - first >= getChildCount()) return;
            longDone = longClick(getChildAt(i - first), i, adapter.getItemId(i));
            if (longDone) press(-1);
        }
    };

    public AbsListView(Context c) {
        this(c, null);
    }

    public AbsListView(Context c, AttributeSet a) {
        this(c, a, android.R.attr.absListViewStyle);
    }

    public AbsListView(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public AbsListView(Context c, AttributeSet set, int attr, int style) {
        super(c, set, attr, style);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setWillNotDraw(false);
        Attrs a = opti$attrs;
        Drawable d = null;
        if (a != null) {
            d = Drawables.get(a, "listSelector");
            onTop = a.bool("drawSelectorOnTop", false);
            bottomUp = a.bool("stackFromBottom", false);
            transcript = a.num("transcriptMode", 0);
            filterable = a.bool("textFilterEnabled", false);
            setChoiceMode(a.num("choiceMode", 0));
        }
        setSelector(d != null ? d : Drawables.stock("opti_press", Theme.of(c)));
    }

    // --- what the two kinds differ in ---

    /** Items beside each other. */
    int columns() {
        return 1;
    }

    /** Space between lines. */
    int gap() {
        return 0;
    }

    /** Measures an item at its place in a line. */
    abstract void measureItem(View v);

    /** Puts an item at its place in a line that starts at y. */
    abstract void place(View v, int column, int y, int height);

    // --- data ---

    public ListAdapter getAdapter() {
        return adapter;
    }

    public void setAdapter(ListAdapter a) {
        if (adapter != null && observer != null) adapter.unregisterDataSetObserver(observer);
        adapter = a;
        if (observer == null) observer = new DataSetObserver() {
            public void onChanged() {
                data();
            }

            public void onInvalidated() {
                data();
            }
        };
        if (a != null) a.registerDataSetObserver(observer);
        removeAllViewsInLayout();
        spare.clear();
        pressed = -1;
        first = offset = 0;
        atEnd = bottomUp;
        if (choice != CHOICE_MODE_NONE) clearChoices();
        select(-1);
        data();
    }

    private void data() {
        stale = true;
        if (!isAttachedToWindow() || getWidth() == 0) pressed = -1;
        else press(-1);
        if (bottomUp && getChildCount() > 0 || transcript == TRANSCRIPT_MODE_NORMAL) atEnd |= !canScrollList(1);
        if (transcript == TRANSCRIPT_MODE_ALWAYS_SCROLL) atEnd = true;
        handleDataChanged();
        showEmpty();
        requestLayout();
    }

    protected void handleDataChanged() {
        if (checkedIds == null || adapter == null || !adapter.hasStableIds()) return;
        // The checked items may be somewhere else now.
        checks.clear();
        LongSparseArray<Integer> now = new LongSparseArray<Integer>();
        for (int i = 0; i < checkedIds.size(); i++) {
            long id = checkedIds.keyAt(i);
            int was = checkedIds.valueAt(i);
            for (int k = Math.max(0, was - 20); k < Math.min(getCount(), was + 20); k++) {
                if (adapter.getItemId(k) != id) continue;
                checks.put(k, true);
                now.put(id, k);
                break;
            }
        }
        checkedIds = now;
        checkedCount = now.size();
        if (mode != null) {
            if (checkedCount == 0) mode.finish();
            else mode.invalidate();
        }
    }

    public void deferNotifyDataSetChanged() {
        data();
    }

    public void setRemoteViewsAdapter(Intent i) {}

    public boolean onRemoteAdapterConnected() {
        return false;
    }

    public void onRemoteAdapterDisconnected() {}

    // --- views of items ---

    private static int type(View v) {
        return ((LayoutParams) v.getLayoutParams()).viewType;
    }

    View item(int i, int at) {
        int type = adapter.getItemViewType(i);
        View old = null;
        for (int k = spare.size() - 1; type >= 0 && k >= 0 && old == null; k--) if (type(spare.get(k)) == type) old = spare.remove(k);
        View v = adapter.getView(i, old, this);
        if (v == null) throw new NullPointerException("The adapter gave no view for item " + i);
        // One that was not used again is worth keeping.
        if (old != null && v != old) spare.add(old);
        ViewGroup.LayoutParams p = v.getLayoutParams();
        LayoutParams own = p == null ? (LayoutParams) generateDefaultLayoutParams() : p instanceof LayoutParams ? (LayoutParams) p : (LayoutParams) generateLayoutParams(p);
        own.viewType = type;
        if (own != p) v.setLayoutParams(own);
        if (v.getParent() == this) removeViewInLayout(v);
        addViewInLayout(v, at, own, true);
        look(v, i);
        measureItem(v);
        return v;
    }

    /** Shows whether an item is checked. */
    private void look(View v, int i) {
        if (choice == CHOICE_MODE_NONE || checks == null) return;
        if (v instanceof Checkable) ((Checkable) v).setChecked(checks.get(i));
        else v.setActivated(checks.get(i));
    }

    void recycle(int at) {
        View v = getChildAt(at);
        removeViewsInLayout(at, 1);
        if (type(v) < 0) return;
        spare.add(v);
        if (onRecycle != null) onRecycle.onMovedToScrapHeap(v);
    }

    public void setRecyclerListener(RecyclerListener l) {
        onRecycle = l;
    }

    public void reclaimViews(List<View> out) {
        for (int i = 0; i < getChildCount(); i++) out.add(getChildAt(i));
        out.addAll(spare);
        removeAllViewsInLayout();
        spare.clear();
        stale = true;
    }

    protected LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
    }

    protected ViewGroup.LayoutParams generateLayoutParams(ViewGroup.LayoutParams p) {
        return new LayoutParams(p);
    }

    public LayoutParams generateLayoutParams(AttributeSet a) {
        return new LayoutParams(getContext(), a);
    }

    protected boolean checkLayoutParams(ViewGroup.LayoutParams p) {
        return p instanceof LayoutParams;
    }

    // --- lines ---

    private int room() {
        return getHeight() - getPaddingTop() - getPaddingBottom();
    }

    /** The height of the line whose first child is at i. */
    private int high(int i) {
        int h = 0;
        for (int k = i; k < Math.min(getChildCount(), i + columns()); k++) h = Math.max(h, getChildAt(k).getMeasuredHeight());
        return h;
    }

    /** Adds the line before the first one and returns its height. */
    private int above() {
        int n = columns();
        first -= n;
        for (int i = 0; i < n; i++) item(first + i, i);
        return high(0) + gap();
    }

    private int below() {
        int from = getChildCount(), at = first + from, n = Math.min(columns(), getCount() - at);
        for (int i = 0; i < n; i++) item(at + i, from + i);
        return high(from);
    }

    /** The height of all lines that wrap, up to a limit. */
    int wrapped(int room) {
        int sum = 0, n = columns(), all = getCount();
        while (getChildCount() > 0) recycle(getChildCount() - 1);
        for (int i = 0; i < all && sum < room && i < 200 * n; i += n) {
            for (int k = i; k < Math.min(all, i + n); k++) item(k, k - i);
            sum += high(0) + (i > 0 ? gap() : 0);
            while (getChildCount() > 0) recycle(getChildCount() - 1);
        }
        stale = true;
        return sum;
    }

    protected void layoutChildren() {}

    protected void onMeasure(int w, int h) {
        super.onMeasure(w, h);
    }

    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        // Items stay in place unless the data changed: a finger may be on one.
        if (stale) {
            if (kept != null && getCount() > 0) {
                first = Math.min(getCount() - 1, kept.first);
                offset = kept.offset;
                kept = null;
            }
            int n = getChildCount();
            View focused = getFocusedChild();
            for (int i = n - 1; i >= 0; i--) if (getChildAt(i) != focused) recycle(i);
            if (focused != null) removeAllViewsInLayout();
        }
        stale = false;
        first -= first % columns();
        for (int i = 0; i < getChildCount(); i++) measureItem(getChildAt(i));
        if (atEnd) end();
        else fill();
        layoutChildren();
        scrolled();
    }

    /** Shows the last item at the bottom. */
    private void end() {
        atEnd = false;
        while (getChildCount() > 0) recycle(getChildCount() - 1);
        int n = getCount();
        if (n > 0) first = (n - 1) / columns() * columns();
        // Too far on purpose: filling pulls it back.
        offset = 0;
        fill();
    }

    /** Adds and removes lines so that they cover the view exactly. */
    void fill() {
        int n = getCount(), room = room(), cols = columns(), gap = gap();
        if (n == 0 || getWidth() <= 0 || room <= 0) return;
        if (first >= n) {
            first = (n - 1) / cols * cols;
            offset = 0;
        }
        while (offset > 0 && first > 0) offset -= above();
        if (offset > 0) offset = 0;
        while (getChildCount() > cols && offset + high(0) + gap <= 0) {
            offset += high(0) + gap;
            for (int i = 0; i < cols; i++) recycle(0);
            first += cols;
        }
        int y = offset;
        for (int i = 0; i < getChildCount(); i += cols) y += high(i) + (i > 0 ? gap : 0);
        while (y < room && first + getChildCount() < n) y += (getChildCount() > 0 ? gap : 0) + below();
        // Past the end: pull the lines down, adding some at the top.
        if (y < room) {
            offset += room - y;
            while (offset > 0 && first > 0) offset -= above();
            if (offset > 0 && !bottomUp) offset = 0;
        }
        y = getPaddingTop() + offset;
        for (int i = 0; i < getChildCount(); i += cols) {
            if (y >= getHeight() - getPaddingBottom() && i > 0) {
                while (getChildCount() > i) recycle(getChildCount() - 1);
                break;
            }
            int h = high(i);
            for (int k = i; k < Math.min(getChildCount(), i + cols); k++) place(getChildAt(k), k - i, y, h);
            y += h + gap;
        }
        if (offset > 0) offset = 0;
    }

    private boolean scroll(int d) {
        int f = first, o = offset;
        offset -= d;
        fill();
        invalidate();
        if (d != 0) scrolled();
        return d == 0 || f != first || o != offset;
    }

    private void scrolled() {
        if (onScroll != null) onScroll.onScroll(this, first, getChildCount(), getCount());
        onScrollChanged(0, 0, 0, 0);
    }

    public void setOnScrollListener(OnScrollListener l) {
        onScroll = l;
        if (l != null) scrolled();
    }

    public int getFirstVisiblePosition() {
        return first;
    }

    public void setSelection(int i) {
        setSelectionFromTop(i, 0);
    }

    public void setSelectionFromTop(int i, int y) {
        if (adapter == null) return;
        i = Math.max(0, Math.min(i, getCount() - 1));
        if (!isInTouchMode()) select(i);
        drag.stop();
        kept = null;
        atEnd = false;
        first = i - i % columns();
        offset = y;
        stale = true;
        requestLayout();
    }

    public void smoothScrollToPosition(int i) {
        if (getChildCount() == 0) {
            setSelection(i);
        } else if (i < first || i == first && offset < 0) {
            glide(i, 0);
        } else if (i > getLastVisiblePosition() || getChildAt(i - first).getBottom() > getHeight() - getPaddingBottom()) {
            View v = getChildAt(getChildCount() - 1);
            int line = v.getHeight() + gap(), more = (i / columns() - getLastVisiblePosition() / columns()) * line;
            drag.glide(v.getBottom() - getHeight() + getPaddingBottom() + more);
        }
    }

    public void smoothScrollToPosition(int i, int bound) {
        smoothScrollToPosition(i);
    }

    public void smoothScrollToPositionFromTop(int i, int y) {
        glide(i, y);
    }

    public void smoothScrollToPositionFromTop(int i, int y, int ms) {
        glide(i, y);
    }

    /** Guesses how far away an item is, as nobody has measured what is between. */
    private void glide(int i, int y) {
        if (getChildCount() == 0) return;
        if (i >= first && i <= getLastVisiblePosition()) {
            drag.glide(getChildAt(i - first).getTop() - getPaddingTop() - y);
            return;
        }
        int line = getChildAt(0).getHeight() + gap(), lines = i / columns() - first / columns();
        if (Math.abs(lines) > 100) setSelectionFromTop(i, y);
        else drag.glide(offset + lines * line - y);
    }

    public void smoothScrollBy(int d, int ms) {
        drag.glide(d);
    }

    public void scrollListBy(int d) {
        scroll(d);
    }

    public void fling(int speed) {
        drag.fling(speed);
    }

    public void setFriction(float f) {}
    public void setVelocityScale(float s) {}

    public boolean canScrollList(int d) {
        int n = getChildCount();
        if (n == 0) return false;
        if (d > 0) return first + n < getCount() || getChildAt(n - 1).getBottom() > getHeight() - getPaddingBottom();
        return first > 0 || getChildAt(0).getTop() < getPaddingTop();
    }

    public boolean canScrollVertically(int d) {
        return canScrollList(d);
    }

    protected int computeVerticalScrollExtent() {
        return getChildCount() == 0 ? 0 : getChildCount() * 100;
    }

    protected int computeVerticalScrollOffset() {
        return getChildCount() == 0 ? 0 : first * 100 - offset * 100 / Math.max(1, getChildAt(0).getHeight());
    }

    protected int computeVerticalScrollRange() {
        return Math.max(getCount() * 100, 0);
    }

    public void setTranscriptMode(int m) {
        transcript = m;
    }

    public int getTranscriptMode() {
        return transcript;
    }

    public void setStackFromBottom(boolean on) {
        if (bottomUp == on) return;
        bottomUp = on;
        atEnd = on;
        stale = true;
        requestLayout();
    }

    public boolean isStackFromBottom() {
        return bottomUp;
    }

    public void invalidateViews() {
        stale = true;
        requestLayout();
        invalidate();
    }

    public int pointToPosition(int x, int y) {
        for (int i = getChildCount() - 1; i >= 0; i--) {
            View v = getChildAt(i);
            if (v.getVisibility() == VISIBLE && x >= v.getLeft() && x < v.getRight() && y >= v.getTop() && y < v.getBottom()) return first + i;
        }
        return INVALID_POSITION;
    }

    public long pointToRowId(int x, int y) {
        int i = pointToPosition(x, y);
        return i < 0 ? INVALID_ROW_ID : adapter.getItemId(i);
    }

    // --- choices ---

    public int getChoiceMode() {
        return choice;
    }

    public void setChoiceMode(int m) {
        choice = m;
        if (mode != null) mode.finish();
        if (m == CHOICE_MODE_NONE) return;
        if (checks == null) checks = new SparseBooleanArray();
        if (checkedIds == null && adapter != null && adapter.hasStableIds()) checkedIds = new LongSparseArray<Integer>();
        if (m == CHOICE_MODE_MULTIPLE_MODAL) {
            clearChoices();
            setLongClickable(true);
        }
    }

    public void setMultiChoiceModeListener(MultiChoiceModeListener l) {
        onChoice = l;
    }

    public int getCheckedItemCount() {
        return checkedCount;
    }

    public boolean isItemChecked(int i) {
        return choice != CHOICE_MODE_NONE && checks != null && checks.get(i);
    }

    public int getCheckedItemPosition() {
        return choice == CHOICE_MODE_SINGLE && checks != null && checks.size() == 1 ? checks.keyAt(0) : INVALID_POSITION;
    }

    public SparseBooleanArray getCheckedItemPositions() {
        return choice == CHOICE_MODE_NONE ? null : checks;
    }

    public long[] getCheckedItemIds() {
        if (choice == CHOICE_MODE_NONE || checks == null || adapter == null) return new long[0];
        long[] r = new long[checkedCount];
        int n = 0;
        for (int i = 0; i < checks.size(); i++) if (checks.valueAt(i) && n < r.length) r[n++] = adapter.getItemId(checks.keyAt(i));
        return r;
    }

    public void clearChoices() {
        if (checks != null) checks.clear();
        if (checkedIds != null) checkedIds.clear();
        checkedCount = 0;
        looks();
    }

    private void looks() {
        for (int i = 0; i < getChildCount(); i++) look(getChildAt(i), first + i);
    }

    public void setItemChecked(int i, boolean on) {
        if (choice == CHOICE_MODE_NONE) return;
        if (on && choice == CHOICE_MODE_MULTIPLE_MODAL && mode == null) begin();
        if (choice == CHOICE_MODE_SINGLE) {
            if (!on && !isItemChecked(i)) return;
            clearChoices();
        }
        boolean was = checks.get(i);
        if (on || choice != CHOICE_MODE_SINGLE) checks.put(i, on);
        if (checkedIds == null && adapter != null && adapter.hasStableIds()) checkedIds = new LongSparseArray<Integer>();
        if (checkedIds != null && adapter != null && i < getCount()) {
            if (on) checkedIds.put(adapter.getItemId(i), i);
            else checkedIds.delete(adapter.getItemId(i));
        }
        if (was != on) checkedCount += on ? 1 : -1;
        if (mode != null && was != on) {
            onChoice.onItemCheckedStateChanged(mode, i, adapter.getItemId(i), on);
            if (checkedCount == 0 && mode != null) mode.finish();
        }
        looks();
        invalidate();
    }

    private void begin() {
        if (onChoice == null) throw new IllegalStateException("AbsListView: attempted to start selection mode for CHOICE_MODE_MULTIPLE_MODAL but no choice mode callback was supplied. Call setMultiChoiceModeListener to set a callback.");
        mode = startActionMode(new ActionMode.Callback() {
            public boolean onCreateActionMode(ActionMode m, Menu menu) {
                return onChoice.onCreateActionMode(m, menu);
            }

            public boolean onPrepareActionMode(ActionMode m, Menu menu) {
                return onChoice.onPrepareActionMode(m, menu);
            }

            public boolean onActionItemClicked(ActionMode m, MenuItem i) {
                return onChoice.onActionItemClicked(m, i);
            }

            public void onDestroyActionMode(ActionMode m) {
                mode = null;
                onChoice.onDestroyActionMode(m);
                clearChoices();
                requestLayout();
            }
        });
    }

    public boolean performItemClick(View v, int i, long id) {
        boolean done = false, tell = true;
        if (choice == CHOICE_MODE_MULTIPLE || choice == CHOICE_MODE_MULTIPLE_MODAL && mode != null) {
            setItemChecked(i, !checks.get(i));
            tell = mode == null && choice == CHOICE_MODE_MULTIPLE;
            done = true;
        } else if (choice == CHOICE_MODE_SINGLE) {
            if (!checks.get(i)) setItemChecked(i, true);
            done = true;
        }
        return tell ? done | super.performItemClick(v, i, id) : done;
    }

    private boolean longClick(View v, int i, long id) {
        if (choice == CHOICE_MODE_MULTIPLE_MODAL) {
            if (mode == null) begin();
            if (mode != null) setItemChecked(i, true);
            return mode != null;
        }
        OnItemLongClickListener l = getOnItemLongClickListener();
        boolean done = l != null && l.onItemLongClick(this, v, i, id);
        if (!done) {
            menuInfo = info(v, i, id);
            done = super.showContextMenuForChild(this);
        }
        if (done) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        return done;
    }

    ContextMenu.ContextMenuInfo info(View v, int i, long id) {
        return new AdapterContextMenuInfo(v, i, id);
    }

    protected ContextMenu.ContextMenuInfo getContextMenuInfo() {
        return menuInfo;
    }

    public boolean showContextMenuForChild(View v) {
        int i = getPositionForView(v);
        if (i < 0) return false;
        return longClick(getChildAt(i - first), i, adapter.getItemId(i));
    }

    // --- fingers and keys ---

    private void press(int i) {
        if (pressed >= first && pressed - first < getChildCount()) getChildAt(pressed - first).setPressed(false);
        pressed = i;
        removeCallbacks(longPress);
        if (i >= 0) {
            getChildAt(i - first).setPressed(true);
            if (isLongClickable()) postDelayed(longPress, ViewConfiguration.getLongPressTimeout());
        }
        invalidate();
    }

    public boolean onInterceptTouchEvent(MotionEvent e) {
        return drag.intercept(e);
    }

    public boolean onTouchEvent(MotionEvent e) {
        if (!isEnabled()) return isClickable() || isLongClickable();
        boolean dragging = drag.intercept(e);
        drag.touch(e);
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            longDone = false;
            downX = e.getX();
            downY = e.getY();
            int hit = pointToPosition((int) downX, (int) downY);
            press(!dragging && hit >= 0 && adapter.isEnabled(hit) && !getChildAt(hit - first).hasFocusable() ? hit : -1);
        } else if (dragging || e.getAction() == MotionEvent.ACTION_CANCEL) {
            if (pressed >= 0) press(-1);
        } else if (e.getAction() == MotionEvent.ACTION_UP && pressed >= 0) {
            int i = pressed;
            View v = i - first < getChildCount() ? getChildAt(i - first) : null;
            press(-1);
            if (v == null || longDone) return true;
            if (!isFocused() && isFocusableInTouchMode()) requestFocus();
            performItemClick(v, i, adapter.getItemId(i));
        }
        return true;
    }

    public boolean onKeyDown(int code, KeyEvent e) {
        int n = getCount(), at = getSelectedItemPosition(), to = at, cols = columns();
        if (n == 0) return super.onKeyDown(code, e);
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_UP:
                to = at < 0 ? first : at - cols;
                break;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                to = at < 0 ? first : at + cols;
                break;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                to = cols == 1 ? -1 : at - 1;
                break;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                to = cols == 1 ? -1 : at + 1;
                break;
            case KeyEvent.KEYCODE_PAGE_UP:
                to = Math.max(0, at - getChildCount());
                break;
            case KeyEvent.KEYCODE_PAGE_DOWN:
                to = Math.min(n - 1, at + getChildCount());
                break;
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_DPAD_CENTER:
                if (at < 0 || at < first || at > getLastVisiblePosition() || !adapter.isEnabled(at)) return false;
                performItemClick(getChildAt(at - first), at, adapter.getItemId(at));
                return true;
            default:
                return super.onKeyDown(code, e);
        }
        int step = to > at ? 1 : -1;
        while (to >= 0 && to < n && !adapter.isEnabled(to)) to += step;
        if (to < 0 || to >= n) return false;
        select(to);
        smoothScrollToPosition(to);
        invalidate();
        return true;
    }

    public View getSelectedView() {
        int i = getSelectedItemPosition() - first;
        return i >= 0 && i < getChildCount() ? getChildAt(i) : null;
    }

    public void onTouchModeChanged(boolean on) {}

    // --- looks ---

    public void setSelector(int id) {
        setSelector(getContext().getDrawable(id));
    }

    public void setSelector(Drawable d) {
        if (selector != null) selector.setCallback(null);
        selector = d;
        if (d != null) d.setCallback(this);
        invalidate();
    }

    public Drawable getSelector() {
        return selector;
    }

    public void setDrawSelectorOnTop(boolean on) {
        onTop = on;
    }

    protected boolean verifyDrawable(Drawable d) {
        return d != null && d == selector || super.verifyDrawable(d);
    }

    private void drawSelector(Canvas c) {
        int i = pressed >= 0 ? pressed : isFocused() && !isInTouchMode() ? getSelectedItemPosition() : -1;
        if (selector == null || i < first || i - first >= getChildCount()) return;
        View v = getChildAt(i - first);
        Rect r = new Rect(v.getLeft(), v.getTop(), v.getRight(), v.getBottom());
        if (v instanceof SelectionBoundsAdjuster) ((SelectionBoundsAdjuster) v).adjustListItemSelectionBounds(r);
        selector.setState(new int[] {pressed >= 0 ? android.R.attr.state_pressed : android.R.attr.state_selected, android.R.attr.state_enabled, android.R.attr.state_focused, android.R.attr.state_window_focused});
        selector.setBounds(r);
        selector.draw(c);
    }

    protected void dispatchDraw(Canvas c) {
        int n = c.save();
        c.clipRect(0, getPaddingTop() == 0 || !getClipToPadding() ? 0 : getPaddingTop(), getWidth(), getHeight() - (getClipToPadding() ? getPaddingBottom() : 0));
        if (!onTop) drawSelector(c);
        super.dispatchDraw(c);
        if (onTop) drawSelector(c);
        c.restoreToCount(n);
    }

    public int getListPaddingLeft() {
        return getPaddingLeft();
    }

    public int getListPaddingTop() {
        return getPaddingTop();
    }

    public int getListPaddingRight() {
        return getPaddingRight();
    }

    public int getListPaddingBottom() {
        return getPaddingBottom();
    }

    public void setCacheColorHint(int c) {
        hint = c;
    }

    public int getCacheColorHint() {
        return hint;
    }

    public void setFastScrollEnabled(boolean on) {}
    public void setFastScrollAlwaysVisible(boolean on) {}
    public void setFastScrollStyle(int id) {}

    public boolean isFastScrollEnabled() {
        return false;
    }

    public boolean isFastScrollAlwaysVisible() {
        return false;
    }

    public void setSmoothScrollbarEnabled(boolean on) {}

    public boolean isSmoothScrollbarEnabled() {
        return true;
    }

    public void setScrollingCacheEnabled(boolean on) {}

    public boolean isScrollingCacheEnabled() {
        return false;
    }

    public void setScrollIndicators(View up, View down) {}

    // --- filtering ---

    public void setTextFilterEnabled(boolean on) {
        filterable = on;
    }

    public boolean isTextFilterEnabled() {
        return filterable;
    }

    public void setFilterText(String s) {
        if (!filterable || TextUtils.isEmpty(s) || !(adapter instanceof Filterable)) return;
        filter = s;
        ((Filterable) adapter).getFilter().filter(s, this);
    }

    public CharSequence getTextFilter() {
        return filter;
    }

    public void clearTextFilter() {
        if (filter == null) return;
        filter = null;
        if (adapter instanceof Filterable) ((Filterable) adapter).getFilter().filter("", this);
    }

    public boolean hasTextFilter() {
        return filter != null;
    }

    protected boolean isInFilterMode() {
        return filter != null;
    }

    public void onFilterComplete(int n) {}
    public void onGlobalLayout() {}
    public void beforeTextChanged(CharSequence s, int from, int before, int after) {}

    public void onTextChanged(CharSequence s, int from, int before, int now) {
        setFilterText(s.toString());
    }

    public void afterTextChanged(Editable e) {}

    // --- keeping ---

    static final class Kept extends BaseSavedState {
        int first, offset, count, choice;
        SparseBooleanArray checks;
        LongSparseArray<Integer> ids;

        Kept(Parcelable above) {
            super(above);
        }
    }

    public Parcelable onSaveInstanceState() {
        Kept k = new Kept(super.onSaveInstanceState());
        k.first = kept != null ? kept.first : first;
        k.offset = kept != null ? kept.offset : offset;
        if (checks != null) k.checks = checks.clone();
        if (checkedIds != null) k.ids = checkedIds.clone();
        k.count = checkedCount;
        return k;
    }

    public void onRestoreInstanceState(Parcelable p) {
        if (!(p instanceof Kept)) {
            super.onRestoreInstanceState(p);
            return;
        }
        Kept k = (Kept) p;
        super.onRestoreInstanceState(k.getSuperState());
        kept = k;
        stale = true;
        if (k.checks != null) checks = k.checks;
        if (k.ids != null) checkedIds = k.ids;
        checkedCount = k.count;
        if (choice == CHOICE_MODE_MULTIPLE_MODAL && checkedCount > 0 && onChoice != null) begin();
        requestLayout();
    }

    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        drag.stop();
        removeCallbacks(longPress);
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.AbsListView";
    }
}

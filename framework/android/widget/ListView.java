package android.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import java.util.ArrayList;
import opti.Drawables;
import opti.Theme;

public class ListView extends AbsListView {
    public class FixedViewInfo {
        public View view;
        public Object data;
        public boolean isSelectable;
    }

    private Drawable divider, overHeader, overFooter;
    private int dividerHeight;
    private boolean headerLines = true, footerLines = true, itemsFocus;
    private final ArrayList<FixedViewInfo> headers = new ArrayList<FixedViewInfo>(), footers = new ArrayList<FixedViewInfo>();

    public ListView(Context c) {
        this(c, null);
    }

    public ListView(Context c, AttributeSet a) {
        this(c, a, android.R.attr.listViewStyle);
    }

    public ListView(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public ListView(Context c, AttributeSet a, int attr, int style) {
        super(c, a, attr, style);
        // A divider that is @null is none, one nobody speaks of is the usual one.
        setDivider(opti$says("divider") ? Drawables.get(opti$attrs, "divider") : Drawables.stock("opti_divider", Theme.of(c)));
        if (opti$attrs == null) return;
        if (opti$attrs.has("dividerHeight")) setDividerHeight(opti$attrs.px("dividerHeight", 0));
        headerLines = opti$attrs.bool("headerDividersEnabled", true);
        footerLines = opti$attrs.bool("footerDividersEnabled", true);
        CharSequence[] l = opti$attrs.ref("entries") == 0 ? null : getResources().getTextArray(opti$attrs.ref("entries"));
        if (l != null) setAdapter(new ArrayAdapter<CharSequence>(c, android.R.layout.simple_list_item_1, l));
    }

    // --- headers and footers ---

    private void add(ArrayList<FixedViewInfo> to, View v, Object data, boolean selectable) {
        FixedViewInfo i = new FixedViewInfo();
        i.view = v;
        i.data = data;
        i.isSelectable = selectable;
        to.add(i);
        if (adapter == null) return;
        if (!(adapter instanceof HeaderViewListAdapter)) super.setAdapter(wrap(adapter));
        else invalidateViews();
    }

    private ListAdapter wrap(ListAdapter a) {
        return new HeaderViewListAdapter(headers, footers, a);
    }

    public void addHeaderView(View v, Object data, boolean selectable) {
        add(headers, v, data, selectable);
    }

    public void addHeaderView(View v) {
        add(headers, v, null, true);
    }

    public int getHeaderViewsCount() {
        return headers.size();
    }

    private boolean remove(ArrayList<FixedViewInfo> l, View v) {
        for (int i = 0; i < l.size(); i++) {
            if (l.get(i).view != v) continue;
            l.remove(i);
            invalidateViews();
            return true;
        }
        return false;
    }

    public boolean removeHeaderView(View v) {
        return remove(headers, v);
    }

    public void addFooterView(View v, Object data, boolean selectable) {
        add(footers, v, data, selectable);
    }

    public void addFooterView(View v) {
        add(footers, v, null, true);
    }

    public int getFooterViewsCount() {
        return footers.size();
    }

    public boolean removeFooterView(View v) {
        return remove(footers, v);
    }

    public ListAdapter getAdapter() {
        return super.getAdapter();
    }

    public void setAdapter(ListAdapter a) {
        super.setAdapter(headers.isEmpty() && footers.isEmpty() ? a : wrap(a));
    }

    // --- layout ---

    int gap() {
        return dividerHeight;
    }

    void measureItem(View v) {
        int w = MeasureSpec.makeMeasureSpec(wide(), MeasureSpec.EXACTLY), h = v.getLayoutParams().height;
        v.measure(getChildMeasureSpec(w, 0, v.getLayoutParams().width), h >= 0 ? MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY) : MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    }

    /** The width of an item, also while measuring. */
    private int wide() {
        return Math.max(0, getMeasuredWidth() - getPaddingLeft() - getPaddingRight());
    }

    void place(View v, int column, int y, int h) {
        v.layout(getPaddingLeft(), y, getPaddingLeft() + v.getMeasuredWidth(), y + v.getMeasuredHeight());
    }

    protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        if (MeasureSpec.getMode(w) == MeasureSpec.UNSPECIFIED) width = getCount() == 0 ? Theme.px(200) : opti.Menus.width(this);
        int room = MeasureSpec.getMode(h) == MeasureSpec.UNSPECIFIED ? Integer.MAX_VALUE : MeasureSpec.getSize(h), pad = getPaddingTop() + getPaddingBottom();
        boolean same = width == getMeasuredWidth();
        int before = getMeasuredHeight();
        setMeasuredDimension(width, room == Integer.MAX_VALUE ? 0 : room);
        if (MeasureSpec.getMode(h) == MeasureSpec.EXACTLY || width <= 0) return;
        if (!stale && same && getChildCount() > 0 && getChildCount() < getCount()) {
            // Not all of them fit last time.
            setMeasuredDimension(width, Math.min(room, before));
            return;
        }
        if (stale || getChildCount() == 0 || !same) {
            setMeasuredDimension(width, Math.min(room, wrapped(room) + pad));
            return;
        }
        int sum = pad;
        for (int i = 0; i < getChildCount(); i++) {
            measureItem(getChildAt(i));
            sum += getChildAt(i).getMeasuredHeight() + (i > 0 ? dividerHeight : 0);
        }
        setMeasuredDimension(width, Math.min(room, sum));
    }

    // --- looks ---

    public Drawable getDivider() {
        return divider;
    }

    public void setDivider(Drawable d) {
        divider = d;
        dividerHeight = d == null ? 0 : Math.max(0, d.getIntrinsicHeight());
        requestLayout();
        invalidate();
    }

    public int getDividerHeight() {
        return dividerHeight;
    }

    public void setDividerHeight(int h) {
        dividerHeight = h;
        requestLayout();
        invalidate();
    }

    public void setHeaderDividersEnabled(boolean on) {
        headerLines = on;
        invalidate();
    }

    public boolean areHeaderDividersEnabled() {
        return headerLines;
    }

    public void setFooterDividersEnabled(boolean on) {
        footerLines = on;
        invalidate();
    }

    public boolean areFooterDividersEnabled() {
        return footerLines;
    }

    public void setOverscrollHeader(Drawable d) {
        overHeader = d;
    }

    public Drawable getOverscrollHeader() {
        return overHeader;
    }

    public void setOverscrollFooter(Drawable d) {
        overFooter = d;
    }

    public Drawable getOverscrollFooter() {
        return overFooter;
    }

    /** Drawn over the divider after item i; an ExpandableListView has one for children. */
    Drawable divider(int i) {
        return divider;
    }

    protected void dispatchDraw(Canvas c) {
        super.dispatchDraw(c);
        if (divider == null || dividerHeight <= 0) return;
        int n = getCount();
        // A plain colour has no size of its own and takes the whole gap.
        for (int i = 0; i + 1 < getChildCount(); i++) {
            int at = first + i;
            if (!headerLines && at < headers.size() || !footerLines && at + 1 >= n - footers.size()) continue;
            Drawable d = divider(at);
            if (d == null) continue;
            int y = getChildAt(i).getBottom();
            d.setBounds(getPaddingLeft(), y, getWidth() - getPaddingRight(), y + dividerHeight);
            d.draw(c);
        }
    }

    public boolean isOpaque() {
        return getBackground() instanceof ColorDrawable && getBackground().getOpacity() == android.graphics.PixelFormat.OPAQUE;
    }

    // --- the rest ---

    public int getMaxScrollAmount() {
        return getHeight() / 3;
    }

    public void smoothScrollByOffset(int d) {
        smoothScrollToPosition(d < 0 ? first + d : getLastVisiblePosition() + d);
    }

    public void setSelectionAfterHeaderView() {
        setSelection(headers.size());
    }

    public void setItemsCanFocus(boolean on) {
        itemsFocus = on;
    }

    public boolean getItemsCanFocus() {
        return itemsFocus;
    }

    @Deprecated
    public long[] getCheckItemIds() {
        return getCheckedItemIds();
    }

    protected ViewGroup.LayoutParams generateLayoutParams(ViewGroup.LayoutParams p) {
        return super.generateLayoutParams(p);
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.ListView";
    }
}

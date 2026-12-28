package android.widget;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import opti.Attrs;
import opti.Theme;

/** From left to right: navigation, logo, titles, views of the application, actions. */
public class Toolbar extends ViewGroup {
    public interface OnMenuItemClickListener {
        boolean onMenuItemClick(MenuItem i);
    }

    public static class LayoutParams extends android.app.ActionBar.LayoutParams {
        boolean own;

        public LayoutParams(Context c, AttributeSet a) {
            super(c, a);
        }

        public LayoutParams(int w, int h) {
            super(w, h);
            gravity = Gravity.CENTER_VERTICAL | Gravity.LEFT;
        }

        public LayoutParams(int w, int h, int gravity) {
            super(w, h);
            this.gravity = gravity;
        }

        public LayoutParams(int gravity) {
            this(WRAP_CONTENT, MATCH_PARENT, gravity);
        }

        public LayoutParams(ViewGroup.LayoutParams p) {
            super(p);
        }

        public LayoutParams(ViewGroup.MarginLayoutParams p) {
            super(p);
            leftMargin = p.leftMargin;
            topMargin = p.topMargin;
            rightMargin = p.rightMargin;
            bottomMargin = p.bottomMargin;
        }

        public LayoutParams(android.app.ActionBar.LayoutParams p) {
            super(p);
        }

        public LayoutParams(LayoutParams p) {
            super(p);
        }
    }

    private ImageButton navigation;
    private ImageView logo;
    private TextView title, subtitle;
    private CharSequence titleText, subtitleText;
    private int titleColor, subtitleColor, titleStyle, subtitleStyle, insetStart = Theme.px(16), insetEnd, tall;
    private opti.Actions actions;
    private OnMenuItemClickListener listener;
    private int popup;

    public Toolbar(Context c) {
        this(c, null);
    }

    public Toolbar(Context c, AttributeSet a) {
        this(c, a, android.R.attr.toolbarStyle);
    }

    public Toolbar(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public Toolbar(Context c, AttributeSet set, int attr, int style) {
        super(c, set, attr, style);
        Theme t = Theme.of(c);
        titleColor = t.text;
        subtitleColor = t.faint;
        Attrs a = opti$attrs;
        tall = Theme.px(56);
        if (a == null) return;
        popup = a.ref("popupTheme");
        titleStyle = a.ref("titleTextAppearance");
        subtitleStyle = a.ref("subtitleTextAppearance");
        titleColor = a.color("titleTextColor", titleColor);
        subtitleColor = a.color("subtitleTextColor", subtitleColor);
        insetStart = a.px("contentInsetStart", a.px("contentInsetLeft", insetStart));
        insetEnd = a.px("contentInsetEnd", a.px("contentInsetRight", insetEnd));
        if (a.has("title")) setTitle(a.str("title"));
        if (a.has("subtitle")) setSubtitle(a.str("subtitle"));
        if (a.ref("navigationIcon") != 0) setNavigationIcon(a.ref("navigationIcon"));
        if (a.ref("logo") != 0) setLogo(a.ref("logo"));
    }

    private void add(View v) {
        LayoutParams p = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        p.own = true;
        super.addView(v, -1, p);
    }

    private static boolean own(View v) {
        return ((LayoutParams) v.getLayoutParams()).own;
    }

    private TextView text(CharSequence s, float size, boolean bold, int color, int style) {
        TextView v = new TextView(getContext());
        v.setSingleLine(true);
        v.setEllipsize(android.text.TextUtils.TruncateAt.END);
        v.setTextSize(size);
        if (bold) v.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        if (style != 0) v.setTextAppearance(style);
        else v.setTextColor(color);
        v.setText(s);
        add(v);
        return v;
    }

    public void setTitle(CharSequence s) {
        titleText = s;
        if (title == null && s != null && s.length() > 0) title = text(s, 20, true, titleColor, titleStyle);
        else if (title != null) title.setText(s);
        if (title != null) title.setVisibility(s == null || s.length() == 0 ? GONE : VISIBLE);
    }

    public void setTitle(int id) {
        setTitle(getContext().getText(id));
    }

    public CharSequence getTitle() {
        return titleText;
    }

    public void setSubtitle(CharSequence s) {
        subtitleText = s;
        if (subtitle == null && s != null && s.length() > 0) subtitle = text(s, 14, false, subtitleColor, subtitleStyle);
        else if (subtitle != null) subtitle.setText(s);
        if (subtitle != null) subtitle.setVisibility(s == null || s.length() == 0 ? GONE : VISIBLE);
    }

    public void setSubtitle(int id) {
        setSubtitle(getContext().getText(id));
    }

    public CharSequence getSubtitle() {
        return subtitleText;
    }

    public void setTitleTextColor(int c) {
        titleColor = c;
        titleStyle = 0;
        if (title != null) title.setTextColor(c);
    }

    public void setSubtitleTextColor(int c) {
        subtitleColor = c;
        subtitleStyle = 0;
        if (subtitle != null) subtitle.setTextColor(c);
    }

    public void setTitleTextAppearance(Context c, int style) {
        titleStyle = style;
        if (title != null) title.setTextAppearance(style);
    }

    public void setSubtitleTextAppearance(Context c, int style) {
        subtitleStyle = style;
        if (subtitle != null) subtitle.setTextAppearance(style);
    }

    public void setNavigationIcon(Drawable d) {
        if (navigation == null) {
            if (d == null) return;
            navigation = new ImageButton(getContext());
            navigation.setBackground(opti.Drawables.stock("opti_press_round", Theme.of(getContext())));
            navigation.setScaleType(ImageView.ScaleType.CENTER);
            navigation.setMinimumWidth(Theme.px(56));
            navigation.setMinimumHeight(Theme.px(48));
            add(navigation);
        }
        navigation.setImageDrawable(d);
        navigation.setVisibility(d == null ? GONE : VISIBLE);
    }

    public void setNavigationIcon(int id) {
        setNavigationIcon(id == 0 ? null : getContext().getDrawable(id));
    }

    public Drawable getNavigationIcon() {
        return navigation == null ? null : navigation.getDrawable();
    }

    public void setNavigationOnClickListener(OnClickListener l) {
        if (navigation == null) setNavigationIcon(opti.Drawables.stock("opti_up", Theme.of(getContext())));
        navigation.setOnClickListener(l);
    }

    public void setNavigationContentDescription(CharSequence s) {
        if (navigation != null) navigation.setContentDescription(s);
    }

    public void setNavigationContentDescription(int id) {
        if (id != 0) setNavigationContentDescription(getContext().getText(id));
    }

    public CharSequence getNavigationContentDescription() {
        return navigation == null ? null : navigation.getContentDescription();
    }

    public void setLogo(Drawable d) {
        if (logo == null) {
            if (d == null) return;
            logo = new ImageView(getContext());
            add(logo);
        }
        logo.setImageDrawable(d);
        logo.setVisibility(d == null ? GONE : VISIBLE);
    }

    public void setLogo(int id) {
        setLogo(id == 0 ? null : getContext().getDrawable(id));
    }

    public Drawable getLogo() {
        return logo == null ? null : logo.getDrawable();
    }

    public void setLogoDescription(CharSequence s) {}

    public void setPopupTheme(int id) {
        popup = id;
    }

    public int getPopupTheme() {
        return popup;
    }

    public void setContentInsetsRelative(int start, int end) {
        setContentInsetsAbsolute(start, end);
    }

    public void setContentInsetsAbsolute(int l, int r) {
        insetStart = l;
        insetEnd = r;
        requestLayout();
    }

    public int getContentInsetStart() {
        return insetStart;
    }

    public int getContentInsetLeft() {
        return insetStart;
    }

    public int getContentInsetEnd() {
        return insetEnd;
    }

    public int getContentInsetRight() {
        return insetEnd;
    }

    // --- actions ---

    public Menu getMenu() {
        if (actions == null) {
            actions = new opti.Actions(getContext(), new opti.Menus.Owner() {
                public boolean picked(MenuItem i) {
                    return listener != null && listener.onMenuItemClick(i);
                }
            });
            add(actions);
        }
        return actions.menu;
    }

    public void inflateMenu(int id) {
        new MenuInflater(getContext()).inflate(id, getMenu());
    }

    public void setOnMenuItemClickListener(OnMenuItemClickListener l) {
        listener = l;
    }

    public boolean showOverflowMenu() {
        return actions != null && actions.more();
    }

    public boolean hideOverflowMenu() {
        if (actions == null || !actions.open()) return false;
        actions.menu.close();
        return true;
    }

    public boolean isOverflowMenuShowing() {
        return actions != null && actions.open();
    }

    public void dismissPopupMenus() {
        hideOverflowMenu();
    }

    public void setOverflowIcon(Drawable d) {
        getMenu();
        actions.moreIcon(d);
    }

    public Drawable getOverflowIcon() {
        getMenu();
        return actions.moreIcon();
    }

    public boolean hasExpandedActionView() {
        return actions != null && actions.expanded() != null;
    }

    public void collapseActionView() {
        if (hasExpandedActionView()) actions.expanded().collapseActionView();
    }

    // --- layout ---

    public LayoutParams generateLayoutParams(AttributeSet a) {
        return new LayoutParams(getContext(), a);
    }

    protected LayoutParams generateLayoutParams(ViewGroup.LayoutParams p) {
        return p instanceof LayoutParams ? new LayoutParams((LayoutParams) p) : p instanceof android.app.ActionBar.LayoutParams ? new LayoutParams((android.app.ActionBar.LayoutParams) p)
            : p instanceof MarginLayoutParams ? new LayoutParams((MarginLayoutParams) p) : new LayoutParams(p);
    }

    protected LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
    }

    protected boolean checkLayoutParams(ViewGroup.LayoutParams p) {
        return p instanceof LayoutParams;
    }

    private static boolean shown(View v) {
        return v != null && v.getVisibility() != GONE;
    }

    protected void onMeasure(int w, int h) {
        int room = MeasureSpec.getSize(w) - getPaddingLeft() - getPaddingRight(), used = shown(navigation) ? 0 : insetStart, high = 0;
        for (View v : new View[] {navigation, actions, logo}) {
            if (!shown(v)) continue;
            v.measure(MeasureSpec.makeMeasureSpec(Math.max(0, room - used), MeasureSpec.AT_MOST), getChildMeasureSpec(h, getPaddingTop() + getPaddingBottom(), LayoutParams.WRAP_CONTENT));
            used += v.getMeasuredWidth();
            high = Math.max(high, v.getMeasuredHeight());
        }
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (own(v) || !shown(v)) continue;
            measureChildWithMargins(v, w, used + insetEnd, h, 0);
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            used += v.getMeasuredWidth() + p.leftMargin + p.rightMargin;
            high = Math.max(high, v.getMeasuredHeight() + p.topMargin + p.bottomMargin);
        }
        int texts = 0;
        for (TextView v : new TextView[] {title, subtitle}) {
            if (!shown(v)) continue;
            v.measure(MeasureSpec.makeMeasureSpec(Math.max(0, room - used - insetEnd), MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            texts += v.getMeasuredHeight();
        }
        high = Math.max(Math.max(high, texts) + getPaddingTop() + getPaddingBottom(), Math.max(tall, getSuggestedMinimumHeight()));
        setMeasuredDimension(resolveSize(MeasureSpec.getSize(w), w), resolveSize(high, h));
    }

    private int put(View v, int x, int h) {
        int y = getPaddingTop() + (h - v.getMeasuredHeight()) / 2;
        v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
        return x + v.getMeasuredWidth();
    }

    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int x = getPaddingLeft() + (shown(navigation) ? 0 : insetStart), end = r - l - getPaddingRight(), h = b - t - getPaddingTop() - getPaddingBottom();
        if (shown(navigation)) x = put(navigation, x, h);
        if (shown(actions)) {
            end -= actions.getMeasuredWidth();
            put(actions, end, h);
        } else {
            end -= insetEnd;
        }
        if (shown(logo)) x = put(logo, x, h) + Theme.px(8);
        int texts = (shown(title) ? title.getMeasuredHeight() : 0) + (shown(subtitle) ? subtitle.getMeasuredHeight() : 0), y = getPaddingTop() + (h - texts) / 2, wide = 0;
        for (TextView v : new TextView[] {title, subtitle}) {
            if (!shown(v)) continue;
            v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
            y += v.getMeasuredHeight();
            wide = Math.max(wide, v.getMeasuredWidth());
        }
        x += wide;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (own(v) || !shown(v)) continue;
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            int vw = v.getMeasuredWidth(), vh = v.getMeasuredHeight(), g = Gravity.horizontal(p.gravity), vx;
            if (g == Gravity.RIGHT) vx = end -= vw + p.rightMargin;
            else if (g == Gravity.CENTER_HORIZONTAL) vx = Math.max(x + p.leftMargin, Math.min(end - vw, (r - l - vw) / 2));
            else vx = x + p.leftMargin;
            if (g != Gravity.RIGHT) x = vx + vw + p.rightMargin;
            int gy = Gravity.vertical(p.gravity), vy = getPaddingTop() + p.topMargin + (gy == 3 || gy == 7 ? 0 : gy == 5 ? h - vh - p.topMargin - p.bottomMargin : (h - vh - p.topMargin - p.bottomMargin) / 2);
            v.layout(vx, vy, vx + vw, vy + vh);
        }
    }
}

package opti;

import android.app.ActionBar;
import android.app.Activity;
import android.app.FragmentTransaction;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.SpinnerAdapter;
import android.widget.TextView;
import android.widget.Toolbar;
import java.util.ArrayList;

/** The action bar of a window: a tool bar, and a row of tabs under it. */
public final class Bar extends ActionBar {
    private final class One extends Tab {
        private CharSequence text, description;
        private Drawable icon;
        private View custom;
        private Object tag;
        private TabListener listener;
        private View view;

        private One changed() {
            if (tabs.contains(this)) fill();
            return this;
        }

        public int getPosition() {
            return tabs.indexOf(this);
        }

        public Drawable getIcon() {
            return icon;
        }

        public CharSequence getText() {
            return text;
        }

        public Tab setIcon(Drawable d) {
            icon = d;
            return changed();
        }

        public Tab setIcon(int id) {
            return setIcon(context.getDrawable(id));
        }

        public Tab setText(CharSequence s) {
            text = s;
            return changed();
        }

        public Tab setText(int id) {
            return setText(context.getText(id));
        }

        public Tab setCustomView(View v) {
            custom = v;
            return changed();
        }

        public Tab setCustomView(int layout) {
            return setCustomView(LayoutInflater.from(context).inflate(layout, null));
        }

        public View getCustomView() {
            return custom;
        }

        public Tab setTag(Object t) {
            tag = t;
            return this;
        }

        public Object getTag() {
            return tag;
        }

        public Tab setTabListener(TabListener l) {
            listener = l;
            return this;
        }

        public void select() {
            selectTab(this);
        }

        public Tab setContentDescription(int id) {
            return setContentDescription(context.getText(id));
        }

        public Tab setContentDescription(CharSequence s) {
            description = s;
            return this;
        }

        public CharSequence getContentDescription() {
            return description;
        }
    }

    private final Context context;
    private final Theme theme;
    private final LinearLayout all, row;
    private final HorizontalScrollView strip;
    private Toolbar bar;
    private int options = DISPLAY_SHOW_TITLE | DISPLAY_SHOW_HOME, mode;
    private CharSequence title, subtitle;
    private Drawable logo, up;
    private View custom;
    private Spinner spinner;
    private final ArrayList<One> tabs = new ArrayList<One>();
    private One selected;
    private boolean hidden, covered;
    private final ArrayList<OnMenuVisibilityListener> listeners = new ArrayList<OnMenuVisibilityListener>();
    /** What a press on the arrow does. */
    public Runnable onUp;

    public Bar(Context c) {
        this(c, null);
    }

    /** Around the application's own bar, if there is one. */
    public Bar(Context c, Toolbar own) {
        String over = Native.themeAttr(c.getTheme().opti$id(), android.R.attr.actionBarTheme);
        int style = over == null ? 0 : Attrs.source(over);
        context = style == 0 || own != null ? c : new android.view.ContextThemeWrapper(c, style);
        theme = Theme.of(context);
        all = new LinearLayout(context);
        all.setOrientation(LinearLayout.VERTICAL);
        bar = own != null ? own : new Toolbar(context);
        title = own == null ? null : own.getTitle();
        if (own == null) {
            Theme below = Theme.of(c);
            String primary = Native.themeAttr(c.getTheme().opti$id(), android.R.attr.colorPrimary);
            // Dark letters are on a light bar and the other way round.
            Drawable d = primary == null ? null : Drawables.of(primary, c.getTheme().opti$id());
            all.setBackground(d != null ? d : new android.graphics.drawable.ColorDrawable(theme.light == below.light ? below.background : theme.background));
            all.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Theme.px(56)));
        }
        strip = new HorizontalScrollView(context);
        row = new LinearLayout(context);
        strip.addView(row, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Theme.px(48)));
        strip.setVisibility(View.GONE);
        strip.setFillViewport(true);
        if (own == null) all.addView(strip, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    public View view() {
        return all;
    }

    public Toolbar toolbar() {
        return bar;
    }

    public Menu menu() {
        return bar.getMenu();
    }

    public void owner(final Menus.Owner o) {
        bar.setOnMenuItemClickListener(new Toolbar.OnMenuItemClickListener() {
            public boolean onMenuItemClick(MenuItem i) {
                return o.picked(i);
            }
        });
    }

    private void refresh() {
        boolean texts = (options & DISPLAY_SHOW_TITLE) != 0;
        bar.setTitle(texts ? title : null);
        bar.setSubtitle(texts ? subtitle : null);
        bar.setLogo((options & DISPLAY_USE_LOGO) != 0 && (options & DISPLAY_SHOW_HOME) != 0 ? logo : null);
        boolean arrow = (options & DISPLAY_HOME_AS_UP) != 0;
        if (arrow || bar.getNavigationIcon() != null && up == null) bar.setNavigationIcon(arrow ? up != null ? up : Stock.make("opti_up", theme) : null);
        if (arrow) {
            bar.setNavigationOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (onUp != null) onUp.run();
                }
            });
        }
        if (custom != null) custom.setVisibility((options & DISPLAY_SHOW_CUSTOM) != 0 ? View.VISIBLE : View.GONE);
    }

    public Context getThemedContext() {
        return context;
    }

    public void setCustomView(View v) {
        setCustomView(v, v == null || !(v.getLayoutParams() instanceof LayoutParams) ? new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT) : (LayoutParams) v.getLayoutParams());
    }

    public void setCustomView(View v, LayoutParams p) {
        if (custom != null) bar.removeView(custom);
        custom = v;
        if (v != null) bar.addView(v, p);
        refresh();
    }

    public void setCustomView(int layout) {
        setCustomView(LayoutInflater.from(context).inflate(layout, bar, false));
    }

    public View getCustomView() {
        return custom;
    }

    public void setIcon(int id) {}
    public void setIcon(Drawable d) {}

    public void setLogo(int id) {
        setLogo(id == 0 ? null : context.getDrawable(id));
    }

    public void setLogo(Drawable d) {
        logo = d;
        refresh();
    }

    public void setHomeAsUpIndicator(Drawable d) {
        up = d;
        refresh();
    }

    public void setHomeAsUpIndicator(int id) {
        setHomeAsUpIndicator(id == 0 ? null : context.getDrawable(id));
    }

    public void setTitle(CharSequence s) {
        title = s;
        refresh();
    }

    public void setTitle(int id) {
        setTitle(context.getText(id));
    }

    public void setSubtitle(CharSequence s) {
        subtitle = s;
        refresh();
    }

    public void setSubtitle(int id) {
        setSubtitle(context.getText(id));
    }

    public CharSequence getTitle() {
        return title;
    }

    public CharSequence getSubtitle() {
        return subtitle;
    }

    public void setDisplayOptions(int o) {
        options = o;
        refresh();
    }

    public void setDisplayOptions(int o, int mask) {
        setDisplayOptions(options & ~mask | o & mask);
    }

    public int getDisplayOptions() {
        return options;
    }

    public void setBackgroundDrawable(Drawable d) {
        (all.getChildCount() == 0 ? bar : all).setBackground(d);
    }

    public int getHeight() {
        return all.getChildCount() == 0 ? bar.getHeight() : all.getHeight();
    }

    private void refit() {
        (all.getChildCount() == 0 ? bar : all).setVisibility(hidden || covered ? View.GONE : View.VISIBLE);
    }

    /** While there is a bar for what is selected. */
    public void opti$covered(boolean on) {
        covered = on;
        refit();
    }

    public void show() {
        hidden = false;
        refit();
    }

    public void hide() {
        hidden = true;
        refit();
    }

    public boolean isShowing() {
        return !hidden;
    }

    public void addOnMenuVisibilityListener(OnMenuVisibilityListener l) {
        listeners.add(l);
    }

    public void removeOnMenuVisibilityListener(OnMenuVisibilityListener l) {
        listeners.remove(l);
    }

    // --- navigation ---

    public int getNavigationMode() {
        return mode;
    }

    public void setNavigationMode(int m) {
        mode = m;
        strip.setVisibility(m == NAVIGATION_MODE_TABS ? View.VISIBLE : View.GONE);
        if (spinner != null) spinner.setVisibility(m == NAVIGATION_MODE_LIST ? View.VISIBLE : View.GONE);
        if (m == NAVIGATION_MODE_TABS && selected == null && !tabs.isEmpty()) selectTab(tabs.get(0));
    }

    public void setListNavigationCallbacks(SpinnerAdapter a, final OnNavigationListener l) {
        if (spinner == null) {
            spinner = new Spinner(context);
            bar.addView(spinner, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            spinner.setVisibility(mode == NAVIGATION_MODE_LIST ? View.VISIBLE : View.GONE);
        }
        spinner.setAdapter(a);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> p, View v, int i, long id) {
                if (l != null) l.onNavigationItemSelected(i, id);
            }

            public void onNothingSelected(AdapterView<?> p) {}
        });
    }

    public void setSelectedNavigationItem(int i) {
        if (mode == NAVIGATION_MODE_TABS) selectTab(tabs.get(i));
        else if (mode == NAVIGATION_MODE_LIST && spinner != null) spinner.setSelection(i);
        else throw new IllegalStateException("setSelectedNavigationIndex not valid for current navigation mode");
    }

    public int getSelectedNavigationIndex() {
        return mode == NAVIGATION_MODE_TABS ? tabs.indexOf(selected) : mode == NAVIGATION_MODE_LIST && spinner != null ? spinner.getSelectedItemPosition() : -1;
    }

    public int getNavigationItemCount() {
        return mode == NAVIGATION_MODE_TABS ? tabs.size() : mode == NAVIGATION_MODE_LIST && spinner != null ? spinner.getCount() : 0;
    }

    public Tab newTab() {
        return new One();
    }

    public void addTab(Tab t) {
        addTab(t, tabs.size());
    }

    public void addTab(Tab t, boolean select) {
        addTab(t, tabs.size(), select);
    }

    public void addTab(Tab t, int at) {
        addTab(t, at, tabs.isEmpty());
    }

    public void addTab(Tab t, int at, boolean select) {
        if (((One) t).listener == null) throw new IllegalStateException("Action Bar Tab must have a Callback");
        tabs.add(at, (One) t);
        fill();
        if (select) selectTab(t);
    }

    public void removeTab(Tab t) {
        removeTabAt(t.getPosition());
    }

    public void removeTabAt(int i) {
        One t = tabs.remove(i);
        fill();
        if (t != selected) return;
        selected = null;
        if (!tabs.isEmpty()) selectTab(tabs.get(Math.max(0, i - 1)));
    }

    public void removeAllTabs() {
        tabs.clear();
        selected = null;
        fill();
    }

    public void selectTab(Tab t) {
        Activity a = Host.activity(context);
        FragmentTransaction f = a == null || a.isFinishing() ? null : a.getFragmentManager().beginTransaction().disallowAddToBackStack();
        One old = selected;
        selected = (One) t;
        if (old == t) {
            if (old != null) old.listener.onTabReselected(old, f);
        } else {
            if (old != null) old.listener.onTabUnselected(old, f);
            if (t != null) selected.listener.onTabSelected(t, f);
        }
        if (f != null && !f.isEmpty()) f.commit();
        for (One i : tabs) if (i.view != null) i.view.setSelected(i == selected);
    }

    public Tab getSelectedTab() {
        return selected;
    }

    public Tab getTabAt(int i) {
        return tabs.get(i);
    }

    public int getTabCount() {
        return tabs.size();
    }

    private void fill() {
        row.removeAllViews();
        for (final One t : tabs) {
            LinearLayout v = new LinearLayout(context) {
                protected void dispatchDraw(android.graphics.Canvas c) {
                    super.dispatchDraw(c);
                    if (!isSelected()) return;
                    android.graphics.Paint p = new android.graphics.Paint();
                    p.setColor(theme.accent);
                    c.drawRect(0, getHeight() - Theme.px(3), getWidth(), getHeight(), p);
                }
            };
            v.setGravity(Gravity.CENTER);
            v.setPadding(Theme.px(16), 0, Theme.px(16), 0);
            v.setBackground(Stock.make("opti_press", theme));
            if (t.custom != null) {
                if (t.custom.getParent() != null) ((ViewGroup) t.custom.getParent()).removeView(t.custom);
                v.addView(t.custom);
            } else {
                if (t.icon != null) {
                    ImageView i = new ImageView(context);
                    i.setImageDrawable(t.icon);
                    v.addView(i);
                }
                if (t.text != null) {
                    TextView s = new TextView(context);
                    s.setText(t.text);
                    s.setTextColor(theme.text);
                    s.setTextSize(14);
                    s.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                    s.setSingleLine(true);
                    v.addView(s);
                }
            }
            v.setOnClickListener(new View.OnClickListener() {
                public void onClick(View x) {
                    selectTab(t);
                }
            });
            v.setSelected(t == selected);
            t.view = v;
            row.addView(v, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT, 1));
        }
    }
}

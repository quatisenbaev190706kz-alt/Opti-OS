package android.app;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.SpinnerAdapter;

public abstract class ActionBar {
    public static final int NAVIGATION_MODE_STANDARD = 0, NAVIGATION_MODE_LIST = 1, NAVIGATION_MODE_TABS = 2;
    public static final int DISPLAY_USE_LOGO = 1, DISPLAY_SHOW_HOME = 2, DISPLAY_HOME_AS_UP = 4, DISPLAY_SHOW_TITLE = 8, DISPLAY_SHOW_CUSTOM = 16;

    public interface OnNavigationListener {
        boolean onNavigationItemSelected(int at, long id);
    }

    public interface OnMenuVisibilityListener {
        void onMenuVisibilityChanged(boolean on);
    }

    public interface TabListener {
        void onTabSelected(Tab t, FragmentTransaction f);
        void onTabUnselected(Tab t, FragmentTransaction f);
        void onTabReselected(Tab t, FragmentTransaction f);
    }

    public abstract static class Tab {
        public static final int INVALID_POSITION = -1;

        public abstract int getPosition();
        public abstract Drawable getIcon();
        public abstract CharSequence getText();
        public abstract Tab setIcon(Drawable d);
        public abstract Tab setIcon(int id);
        public abstract Tab setText(CharSequence s);
        public abstract Tab setText(int id);
        public abstract Tab setCustomView(View v);
        public abstract Tab setCustomView(int layout);
        public abstract View getCustomView();
        public abstract Tab setTag(Object t);
        public abstract Object getTag();
        public abstract Tab setTabListener(TabListener l);
        public abstract void select();
        public abstract Tab setContentDescription(int id);
        public abstract Tab setContentDescription(CharSequence s);
        public abstract CharSequence getContentDescription();
    }

    public static class LayoutParams extends ViewGroup.MarginLayoutParams {
        public int gravity = Gravity.NO_GRAVITY;

        public LayoutParams(Context c, AttributeSet a) {
            super(c, a);
            opti.Attrs x = opti.Attrs.from(a);
            if (x != null) gravity = x.num("layout_gravity", Gravity.NO_GRAVITY);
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

        public LayoutParams(LayoutParams p) {
            super(p);
            gravity = p.gravity;
        }

        public LayoutParams(ViewGroup.LayoutParams p) {
            super(p);
        }
    }

    public abstract void setCustomView(View v);
    public abstract void setCustomView(View v, LayoutParams p);
    public abstract void setCustomView(int layout);
    public abstract View getCustomView();
    public abstract void setIcon(int id);
    public abstract void setIcon(Drawable d);
    public abstract void setLogo(int id);
    public abstract void setLogo(Drawable d);
    public abstract void setListNavigationCallbacks(SpinnerAdapter a, OnNavigationListener l);
    public abstract void setSelectedNavigationItem(int i);
    public abstract int getSelectedNavigationIndex();
    public abstract int getNavigationItemCount();
    public abstract void setTitle(CharSequence s);
    public abstract void setTitle(int id);
    public abstract void setSubtitle(CharSequence s);
    public abstract void setSubtitle(int id);
    public abstract CharSequence getTitle();
    public abstract CharSequence getSubtitle();
    public abstract void setDisplayOptions(int o);
    public abstract void setDisplayOptions(int o, int mask);
    public abstract int getDisplayOptions();
    public abstract void setBackgroundDrawable(Drawable d);
    public abstract int getNavigationMode();
    public abstract void setNavigationMode(int m);
    public abstract Tab newTab();
    public abstract void addTab(Tab t);
    public abstract void addTab(Tab t, boolean select);
    public abstract void addTab(Tab t, int at);
    public abstract void addTab(Tab t, int at, boolean select);
    public abstract void removeTab(Tab t);
    public abstract void removeTabAt(int i);
    public abstract void removeAllTabs();
    public abstract void selectTab(Tab t);
    public abstract Tab getSelectedTab();
    public abstract Tab getTabAt(int i);
    public abstract int getTabCount();
    public abstract int getHeight();
    public abstract void show();
    public abstract void hide();
    public abstract boolean isShowing();
    public abstract void addOnMenuVisibilityListener(OnMenuVisibilityListener l);
    public abstract void removeOnMenuVisibilityListener(OnMenuVisibilityListener l);

    public void setDisplayUseLogoEnabled(boolean on) {
        setDisplayOptions(on ? DISPLAY_USE_LOGO : 0, DISPLAY_USE_LOGO);
    }

    public void setDisplayShowHomeEnabled(boolean on) {
        setDisplayOptions(on ? DISPLAY_SHOW_HOME : 0, DISPLAY_SHOW_HOME);
    }

    public void setDisplayHomeAsUpEnabled(boolean on) {
        setDisplayOptions(on ? DISPLAY_HOME_AS_UP : 0, DISPLAY_HOME_AS_UP);
    }

    public void setDisplayShowTitleEnabled(boolean on) {
        setDisplayOptions(on ? DISPLAY_SHOW_TITLE : 0, DISPLAY_SHOW_TITLE);
    }

    public void setDisplayShowCustomEnabled(boolean on) {
        setDisplayOptions(on ? DISPLAY_SHOW_CUSTOM : 0, DISPLAY_SHOW_CUSTOM);
    }

    public void setStackedBackgroundDrawable(Drawable d) {}
    public void setSplitBackgroundDrawable(Drawable d) {}
    public void setHomeButtonEnabled(boolean on) {}
    public void setHomeAsUpIndicator(Drawable d) {}
    public void setHomeAsUpIndicator(int id) {}
    public void setHomeActionContentDescription(CharSequence s) {}
    public void setHomeActionContentDescription(int id) {}
    public void setHideOnContentScrollEnabled(boolean on) {}
    public void setHideOffset(int px) {}
    public void setElevation(float v) {}

    public boolean isHideOnContentScrollEnabled() {
        return false;
    }

    public int getHideOffset() {
        return 0;
    }

    public float getElevation() {
        return 0;
    }

    public abstract Context getThemedContext();
}

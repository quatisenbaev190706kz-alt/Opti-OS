package android.view;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;

public interface MenuItem {
    int SHOW_AS_ACTION_NEVER = 0, SHOW_AS_ACTION_IF_ROOM = 1, SHOW_AS_ACTION_ALWAYS = 2, SHOW_AS_ACTION_WITH_TEXT = 4, SHOW_AS_ACTION_COLLAPSE_ACTION_VIEW = 8;

    interface OnMenuItemClickListener {
        boolean onMenuItemClick(MenuItem i);
    }

    interface OnActionExpandListener {
        boolean onMenuItemActionExpand(MenuItem i);
        boolean onMenuItemActionCollapse(MenuItem i);
    }

    int getItemId();
    int getGroupId();
    int getOrder();
    MenuItem setTitle(CharSequence s);
    MenuItem setTitle(int id);
    CharSequence getTitle();
    MenuItem setTitleCondensed(CharSequence s);
    CharSequence getTitleCondensed();
    MenuItem setIcon(Drawable d);
    MenuItem setIcon(int id);
    Drawable getIcon();
    MenuItem setIntent(Intent i);
    Intent getIntent();
    MenuItem setShortcut(char number, char letter);
    MenuItem setNumericShortcut(char c);
    char getNumericShortcut();
    MenuItem setAlphabeticShortcut(char c);
    char getAlphabeticShortcut();
    MenuItem setCheckable(boolean on);
    boolean isCheckable();
    MenuItem setChecked(boolean on);
    boolean isChecked();
    MenuItem setVisible(boolean on);
    boolean isVisible();
    MenuItem setEnabled(boolean on);
    boolean isEnabled();
    boolean hasSubMenu();
    SubMenu getSubMenu();
    MenuItem setOnMenuItemClickListener(OnMenuItemClickListener l);
    ContextMenu.ContextMenuInfo getMenuInfo();
    void setShowAsAction(int how);
    MenuItem setShowAsActionFlags(int how);
    MenuItem setActionView(View v);
    MenuItem setActionView(int layout);
    View getActionView();
    MenuItem setActionProvider(ActionProvider p);
    ActionProvider getActionProvider();
    boolean expandActionView();
    boolean collapseActionView();
    boolean isActionViewExpanded();
    MenuItem setOnActionExpandListener(OnActionExpandListener l);

    // Since Android 8.
    default MenuItem setContentDescription(CharSequence s) {
        return this;
    }

    default CharSequence getContentDescription() {
        return null;
    }

    default MenuItem setTooltipText(CharSequence s) {
        return this;
    }

    default CharSequence getTooltipText() {
        return null;
    }

    default MenuItem setIconTintList(ColorStateList c) {
        return this;
    }

    default ColorStateList getIconTintList() {
        return null;
    }

    default MenuItem setIconTintMode(PorterDuff.Mode m) {
        return this;
    }

    default PorterDuff.Mode getIconTintMode() {
        return null;
    }
}

package android.view;

import android.graphics.drawable.Drawable;

public interface SubMenu extends Menu {
    SubMenu setHeaderTitle(int id);
    SubMenu setHeaderTitle(CharSequence s);
    SubMenu setHeaderIcon(int id);
    SubMenu setHeaderIcon(Drawable d);
    SubMenu setHeaderView(View v);
    void clearHeader();
    SubMenu setIcon(int id);
    SubMenu setIcon(Drawable d);
    MenuItem getItem();
}

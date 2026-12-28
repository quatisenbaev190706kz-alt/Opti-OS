package android.view;

import android.graphics.drawable.Drawable;

public interface ContextMenu extends Menu {
    interface ContextMenuInfo {}

    ContextMenu setHeaderTitle(int id);
    ContextMenu setHeaderTitle(CharSequence s);
    ContextMenu setHeaderIcon(int id);
    ContextMenu setHeaderIcon(Drawable d);
    ContextMenu setHeaderView(View v);
    void clearHeader();
}

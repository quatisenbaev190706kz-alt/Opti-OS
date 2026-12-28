package android.widget;

import android.content.Context;
import android.database.Cursor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

public abstract class ResourceCursorAdapter extends CursorAdapter {
    private int layout, dropDown;

    @Deprecated
    public ResourceCursorAdapter(Context c, int layout, Cursor cursor) {
        super(c, cursor);
        this.layout = dropDown = layout;
    }

    public ResourceCursorAdapter(Context c, int layout, Cursor cursor, boolean auto) {
        super(c, cursor, auto);
        this.layout = dropDown = layout;
    }

    public ResourceCursorAdapter(Context c, int layout, Cursor cursor, int flags) {
        super(c, cursor, flags);
        this.layout = dropDown = layout;
    }

    public View newView(Context c, Cursor cursor, ViewGroup parent) {
        return LayoutInflater.from(c).inflate(layout, parent, false);
    }

    public View newDropDownView(Context c, Cursor cursor, ViewGroup parent) {
        return LayoutInflater.from(c).inflate(dropDown, parent, false);
    }

    public void setViewResource(int id) {
        layout = id;
    }

    public void setDropDownViewResource(int id) {
        dropDown = id;
    }
}

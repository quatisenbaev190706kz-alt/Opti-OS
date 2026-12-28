package android.widget;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.view.View;

public class SimpleCursorAdapter extends ResourceCursorAdapter {
    public interface ViewBinder {
        boolean setViewValue(View v, Cursor c, int column);
    }

    public interface CursorToStringConverter {
        CharSequence convertToString(Cursor c);
    }

    protected int[] mFrom, mTo;
    private String[] names;
    private ViewBinder binder;
    private CursorToStringConverter converter;
    private int text = -1;

    @Deprecated
    public SimpleCursorAdapter(Context c, int layout, Cursor cursor, String[] from, int[] to) {
        super(c, layout, cursor);
        mTo = to;
        names = from;
        columns(cursor);
    }

    public SimpleCursorAdapter(Context c, int layout, Cursor cursor, String[] from, int[] to, int flags) {
        super(c, layout, cursor, flags);
        mTo = to;
        names = from;
        columns(cursor);
    }

    private void columns(Cursor c) {
        mFrom = c == null || names == null ? null : new int[names.length];
        for (int i = 0; mFrom != null && i < mFrom.length; i++) mFrom[i] = c.getColumnIndexOrThrow(names[i]);
    }

    public void bindView(View all, Context context, Cursor c) {
        for (int i = 0; mTo != null && mFrom != null && i < mTo.length; i++) {
            View v = all.findViewById(mTo[i]);
            if (v == null || binder != null && binder.setViewValue(v, c, mFrom[i])) continue;
            String s = c.getString(mFrom[i]);
            if (s == null) s = "";
            if (v instanceof TextView) setViewText((TextView) v, s);
            else if (v instanceof ImageView) setViewImage((ImageView) v, s);
            else throw new IllegalStateException(v.getClass().getName() + " is not a view that can be bounds by this SimpleCursorAdapter");
        }
    }

    public ViewBinder getViewBinder() {
        return binder;
    }

    public void setViewBinder(ViewBinder b) {
        binder = b;
    }

    public void setViewImage(ImageView v, String s) {
        try {
            v.setImageResource(Integer.parseInt(s));
        } catch (NumberFormatException e) {
            v.setImageURI(Uri.parse(s));
        }
    }

    public void setViewText(TextView v, String s) {
        v.setText(s);
    }

    public int getStringConversionColumn() {
        return text;
    }

    public void setStringConversionColumn(int i) {
        text = i;
    }

    public CursorToStringConverter getCursorToStringConverter() {
        return converter;
    }

    public void setCursorToStringConverter(CursorToStringConverter c) {
        converter = c;
    }

    public CharSequence convertToString(Cursor c) {
        return converter != null ? converter.convertToString(c) : text >= 0 ? c.getString(text) : super.convertToString(c);
    }

    public Cursor swapCursor(Cursor c) {
        columns(c);
        return super.swapCursor(c);
    }

    public void changeCursorAndColumns(Cursor c, String[] from, int[] to) {
        names = from;
        mTo = to;
        columns(c);
        changeCursor(c);
    }
}

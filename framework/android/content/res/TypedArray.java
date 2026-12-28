package android.content.res;

import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import opti.Attrs;
import opti.Drawables;

public class TypedArray implements AutoCloseable {
    private final Resources resources;
    private final String[] v;
    private final int theme;

    TypedArray(Resources r, String[] v, int theme) {
        resources = r;
        this.v = v;
        this.theme = theme;
    }

    public int length() {
        return v.length;
    }

    public int getIndexCount() {
        int n = 0;
        for (int i = 0; i < v.length; i++) if (hasValue(i)) n++;
        return n;
    }

    public int getIndex(int at) {
        for (int i = 0; i < v.length; i++) if (hasValue(i) && at-- == 0) return i;
        return 0;
    }

    public Resources getResources() {
        return resources;
    }

    private boolean is(int i, String types) {
        return v[i] != null && types.indexOf(v[i].charAt(0)) >= 0;
    }

    private boolean file(int i) {
        return is(i, "r") && !v[i].equals("r:0");
    }

    public boolean hasValue(int i) {
        return v[i] != null && !v[i].equals("r:0");
    }

    public boolean hasValueOrEmpty(int i) {
        return v[i] != null;
    }

    public CharSequence getText(int i) {
        return getString(i);
    }

    public String getString(int i) {
        if (!hasValue(i)) return null;
        if (file(i)) return opti.Native.file(Attrs.source(v[i]));
        return is(i, "b") ? String.valueOf(v[i].endsWith("1")) : Attrs.body(v[i]);
    }

    public String getNonResourceString(int i) {
        return is(i, "s") && Attrs.source(v[i]) == 0 ? Attrs.body(v[i]) : null;
    }

    public boolean getBoolean(int i, boolean other) {
        return is(i, "bi") ? !Attrs.body(v[i]).equals("0") : is(i, "s") ? Attrs.body(v[i]).equals("true") : other;
    }

    public int getInt(int i, int other) {
        if (is(i, "f")) return (int) Float.parseFloat(Attrs.body(v[i]));
        return is(i, "bic") ? Integer.parseInt(Attrs.body(v[i])) : other;
    }

    public int getInteger(int i, int other) {
        return getInt(i, other);
    }

    public float getFloat(int i, float other) {
        try {
            return is(i, "fis") ? Float.parseFloat(Attrs.body(v[i])) : other;
        } catch (NumberFormatException e) {
            return other;
        }
    }

    public int getColor(int i, int other) {
        return file(i) ? Drawables.color(Attrs.source(v[i]), theme, other) : is(i, "ci") ? Integer.parseInt(Attrs.body(v[i])) : other;
    }

    public ColorStateList getColorStateList(int i) {
        return file(i) ? Drawables.colors(Attrs.source(v[i]), theme) : is(i, "ci") ? ColorStateList.valueOf(getColor(i, 0)) : null;
    }

    public float getDimension(int i, float other) {
        return is(i, "d") ? Float.parseFloat(Attrs.body(v[i])) : other;
    }

    public int getDimensionPixelOffset(int i, int other) {
        return (int) getDimension(i, other);
    }

    public int getDimensionPixelSize(int i, int other) {
        if (!is(i, "d")) return other;
        float f = getDimension(i, other);
        int n = Math.round(f);
        return n != 0 || f == 0 ? n : f > 0 ? 1 : -1;
    }

    /** Also match_parent and wrap_content. */
    public int getLayoutDimension(int i, int other) {
        return is(i, "i") ? getInt(i, other) : getDimensionPixelSize(i, other);
    }

    public int getLayoutDimension(int i, String name) {
        if (!is(i, "id")) throw new RuntimeException("You must supply a " + name + " attribute.");
        return getLayoutDimension(i, 0);
    }

    public float getFraction(int i, int base, int parent, float other) {
        if (!is(i, "p")) return other;
        float f = Float.parseFloat(Attrs.body(v[i]));
        return f > 500 ? (f - 1000) * parent : f * base;
    }

    public int getResourceId(int i, int other) {
        int r = v[i] == null ? 0 : Attrs.source(v[i]);
        return r == 0 ? other : r;
    }

    public Drawable getDrawable(int i) {
        return hasValue(i) ? Drawables.of(v[i], theme) : null;
    }

    public CharSequence[] getTextArray(int i) {
        int r = getResourceId(i, 0);
        return r == 0 ? null : resources.getTextArray(r);
    }

    public int getType(int i) {
        TypedValue t = new TypedValue();
        return getValue(i, t) ? t.type : TypedValue.TYPE_NULL;
    }

    public boolean getValue(int i, TypedValue out) {
        if (!hasValue(i)) return false;
        out.opti$set(v[i]);
        return true;
    }

    public TypedValue peekValue(int i) {
        TypedValue t = new TypedValue();
        return getValue(i, t) ? t : null;
    }

    public String getPositionDescription() {
        return "Binary XML file";
    }

    public int getChangingConfigurations() {
        return 0;
    }

    public android.graphics.Typeface getFont(int i) {
        String s = getString(i);
        return s == null ? null : android.graphics.Typeface.create(s, 0);
    }

    public void recycle() {}
    public void close() {}
}

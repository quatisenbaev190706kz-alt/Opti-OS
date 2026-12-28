package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import java.util.Arrays;
import opti.Attrs;
import opti.Theme;

/** Cells of rows and columns, each as large as what is in it. */
public class GridLayout extends ViewGroup {
    public static final int HORIZONTAL = 0, VERTICAL = 1, UNDEFINED = Integer.MIN_VALUE, ALIGN_BOUNDS = 0, ALIGN_MARGINS = 1;

    public static abstract class Alignment {
        /** Where something of a size goes in some room, for one axis. */
        abstract int at(int room, int size);
    }

    private static final class Place extends Alignment {
        private final int gravity;

        Place(int g) {
            gravity = g;
        }

        int at(int room, int size) {
            return Gravity.place(gravity, room, size);
        }
    }

    public static final Alignment LEFT = new Place(Gravity.LEFT), START = LEFT, TOP = new Place(Gravity.TOP), CENTER = new Place(Gravity.CENTER_HORIZONTAL);
    public static final Alignment RIGHT = new Place(Gravity.RIGHT), END = RIGHT, BOTTOM = new Place(Gravity.BOTTOM), FILL = new Place(Gravity.LEFT), BASELINE = new Place(Gravity.TOP);
    private static final Alignment OWN = new Place(Gravity.LEFT);

    public static class Spec {
        final int start, size;
        final Alignment align;
        final float weight;

        Spec(int start, int size, Alignment a, float weight) {
            this.start = start;
            this.size = Math.max(1, size);
            align = a;
            this.weight = weight;
        }

        public boolean equals(Object o) {
            return o instanceof Spec && ((Spec) o).start == start && ((Spec) o).size == size && ((Spec) o).align == align;
        }

        public int hashCode() {
            return start * 31 + size;
        }
    }

    public static Spec spec(int start, int size, Alignment a, float weight) {
        return new Spec(start, size, a, weight);
    }

    public static Spec spec(int start, Alignment a, float weight) {
        return new Spec(start, 1, a, weight);
    }

    public static Spec spec(int start, int size, float weight) {
        return new Spec(start, size, OWN, weight);
    }

    public static Spec spec(int start, float weight) {
        return new Spec(start, 1, OWN, weight);
    }

    public static Spec spec(int start, int size, Alignment a) {
        return new Spec(start, size, a, 0);
    }

    public static Spec spec(int start, Alignment a) {
        return new Spec(start, 1, a, 0);
    }

    public static Spec spec(int start, int size) {
        return new Spec(start, size, OWN, 0);
    }

    public static Spec spec(int start) {
        return new Spec(start, 1, OWN, 0);
    }

    public static class LayoutParams extends MarginLayoutParams {
        public Spec rowSpec, columnSpec;
        /** Where it goes, once those without a place have got one. */
        int row, column;
        boolean margins = true;

        public LayoutParams(Spec row, Spec column) {
            super(WRAP_CONTENT, WRAP_CONTENT);
            rowSpec = row;
            columnSpec = column;
            margins = false;
        }

        public LayoutParams() {
            this(spec(UNDEFINED), spec(UNDEFINED));
        }

        public LayoutParams(ViewGroup.LayoutParams p) {
            super(p);
            rowSpec = columnSpec = spec(UNDEFINED);
        }

        public LayoutParams(MarginLayoutParams p) {
            super(p);
            rowSpec = columnSpec = spec(UNDEFINED);
        }

        public LayoutParams(LayoutParams p) {
            super((MarginLayoutParams) p);
            rowSpec = p.rowSpec;
            columnSpec = p.columnSpec;
            margins = p.margins;
        }

        public LayoutParams(Context c, AttributeSet set) {
            super(c, set);
            Attrs a = Attrs.from(set);
            margins = a.has("layout_margin") || a.has("layout_marginLeft") || a.has("layout_marginTop") || a.has("layout_marginRight") || a.has("layout_marginBottom");
            gravity(a.num("layout_gravity", 0), a.num("layout_row", UNDEFINED), a.num("layout_rowSpan", 1), a.real("layout_rowWeight", 0), a.num("layout_column", UNDEFINED), a.num("layout_columnSpan", 1), a.real("layout_columnWeight", 0));
        }

        private static Alignment of(int g, boolean across) {
            int one = across ? g & Gravity.HORIZONTAL_GRAVITY_MASK : g & Gravity.VERTICAL_GRAVITY_MASK;
            if (one == 0) return OWN;
            if (one == (across ? Gravity.FILL_HORIZONTAL : Gravity.FILL_VERTICAL)) return FILL;
            one = across ? Gravity.horizontal(g) : Gravity.vertical(g);
            return one == Gravity.LEFT ? LEFT : one == Gravity.RIGHT ? RIGHT : one == Gravity.TOP ? TOP : one == Gravity.BOTTOM ? BOTTOM : CENTER;
        }

        private void gravity(int g, int row, int rows, float rw, int column, int columns, float cw) {
            rowSpec = spec(row, rows, of(g, false), rw);
            columnSpec = spec(column, columns, of(g, true), cw);
        }

        public void setGravity(int g) {
            gravity(g, rowSpec.start, rowSpec.size, rowSpec.weight, columnSpec.start, columnSpec.size, columnSpec.weight);
        }
    }

    private int rows = UNDEFINED, columns = UNDEFINED, orientation, alignment = ALIGN_MARGINS;
    private boolean defaults;
    private int[] wide = {}, tall = {};

    public GridLayout(Context c) {
        this(c, null);
    }

    public GridLayout(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public GridLayout(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public GridLayout(Context c, AttributeSet set, int attr, int style) {
        super(c, set, attr, style);
        Attrs a = opti$attrs;
        if (a == null) return;
        rows = a.num("rowCount", UNDEFINED);
        columns = a.num("columnCount", UNDEFINED);
        orientation = a.num("orientation", HORIZONTAL);
        defaults = a.bool("useDefaultMargins", false);
        alignment = a.num("alignmentMode", ALIGN_MARGINS);
    }

    public int getOrientation() {
        return orientation;
    }

    public void setOrientation(int o) {
        orientation = o;
        requestLayout();
    }

    public int getRowCount() {
        place();
        return tall.length;
    }

    public void setRowCount(int n) {
        rows = n;
        requestLayout();
    }

    public int getColumnCount() {
        place();
        return wide.length;
    }

    public void setColumnCount(int n) {
        columns = n;
        requestLayout();
    }

    public boolean getUseDefaultMargins() {
        return defaults;
    }

    public void setUseDefaultMargins(boolean on) {
        defaults = on;
        requestLayout();
    }

    public int getAlignmentMode() {
        return alignment;
    }

    public void setAlignmentMode(int m) {
        alignment = m;
    }

    public boolean isRowOrderPreserved() {
        return true;
    }

    public void setRowOrderPreserved(boolean on) {}

    public boolean isColumnOrderPreserved() {
        return true;
    }

    public void setColumnOrderPreserved(boolean on) {}

    public LayoutParams generateLayoutParams(AttributeSet a) {
        return new LayoutParams(getContext(), a);
    }

    protected LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams();
    }

    protected LayoutParams generateLayoutParams(ViewGroup.LayoutParams p) {
        return p instanceof LayoutParams ? new LayoutParams((LayoutParams) p) : p instanceof MarginLayoutParams ? new LayoutParams((MarginLayoutParams) p) : new LayoutParams(p);
    }

    protected boolean checkLayoutParams(ViewGroup.LayoutParams p) {
        return p instanceof LayoutParams;
    }

    /** Finds a cell for everything, in the order of the children. */
    private void place() {
        boolean across = orientation == HORIZONTAL;
        int limit = across ? columns : rows, minor = 0, major = 0, nr = Math.max(0, rows), nc = Math.max(0, columns);
        // How far each line of the minor axis is taken.
        int[] taken = new int[Math.max(1, limit > 0 ? limit : 64)];
        for (int i = 0; i < getChildCount(); i++) {
            LayoutParams p = (LayoutParams) getChildAt(i).getLayoutParams();
            Spec a = across ? p.columnSpec : p.rowSpec, b = across ? p.rowSpec : p.columnSpec;
            int size = Math.min(a.size, taken.length);
            if (b.start != UNDEFINED) major = b.start;
            if (a.start != UNDEFINED) {
                if (a.start < minor && b.start == UNDEFINED) major++;
                minor = Math.min(a.start, taken.length - size);
            }
            if (limit > 0 && (a.start == UNDEFINED || b.start == UNDEFINED)) while (true) {
                boolean free = minor + size <= limit;
                for (int k = minor; free && k < minor + size; k++) free = taken[k] <= major;
                if (free) break;
                if (a.start != UNDEFINED) {
                    major++;
                } else if (minor + size < limit) {
                    minor++;
                } else {
                    minor = 0;
                    major++;
                }
            }
            for (int k = minor; k < minor + size && k < taken.length; k++) taken[k] = Math.max(taken[k], major + b.size);
            p.column = across ? minor : major;
            p.row = across ? major : minor;
            nc = Math.max(nc, p.column + p.columnSpec.size);
            nr = Math.max(nr, p.row + p.rowSpec.size);
            minor += size;
        }
        if (wide.length != nc) wide = new int[nc];
        if (tall.length != nr) tall = new int[nr];
    }

    private int margin(LayoutParams p, int side) {
        if (defaults && !p.margins) return Theme.px(4);
        return side == 0 ? p.leftMargin : side == 1 ? p.topMargin : side == 2 ? p.rightMargin : p.bottomMargin;
    }

    private int margins(LayoutParams p, boolean across) {
        return across ? margin(p, 0) + margin(p, 2) : margin(p, 1) + margin(p, 3);
    }

    /** How large the lines of an axis have to be, and then what is left for those that can grow. */
    private void sizes(int[] lines, boolean across, int room) {
        Arrays.fill(lines, 0);
        float[] weights = new float[lines.length];
        boolean[] grows = new boolean[lines.length];
        for (int pass = 1; pass <= lines.length; pass++) for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            Spec s = across ? p.columnSpec : p.rowSpec;
            int size = Math.min(s.size, lines.length), at = across ? p.column : p.row;
            if (v.getVisibility() == GONE || size != pass || at < 0) continue;
            int need = (across ? v.getMeasuredWidth() : v.getMeasuredHeight()) + margins(p, across), have = 0;
            for (int k = at; k < at + size && k < lines.length; k++) {
                have += lines[k];
                if (size == 1) weights[k] = Math.max(weights[k], s.weight);
                if (size == 1 && s.align != OWN) grows[k] = true;
            }
            if (need > have) lines[Math.min(lines.length, at + size) - 1] += need - have;
        }
        if (room < 0) return;
        float all = 0;
        int sum = 0;
        for (float x : weights) all += x;
        for (int x : lines) sum += x;
        if (all == 0) {
            // Without weights the last line that says how it is aligned takes the rest.
            for (int i = lines.length - 1; i >= 0 && all == 0 && room > sum; i--) if (grows[i]) all = weights[i] = 1;
        }
        int spare = room - sum;
        for (int i = 0; i < lines.length && all > 0; i++) {
            int part = Math.max(-lines[i], Math.round(spare * weights[i] / all));
            all -= weights[i];
            spare -= part;
            lines[i] += part;
        }
    }

    private static int sum(int[] l, int from, int n) {
        int s = 0;
        for (int i = from; i < from + n && i < l.length; i++) s += l[i];
        return s;
    }

    protected void onMeasure(int w, int h) {
        place();
        int pw = getPaddingLeft() + getPaddingRight(), ph = getPaddingTop() + getPaddingBottom();
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            v.measure(getChildMeasureSpec(w, pw + margins(p, true), p.width == LayoutParams.MATCH_PARENT ? LayoutParams.WRAP_CONTENT : p.width), getChildMeasureSpec(h, ph + margins(p, false), p.height == LayoutParams.MATCH_PARENT ? LayoutParams.WRAP_CONTENT : p.height));
        }
        sizes(wide, true, MeasureSpec.getMode(w) == MeasureSpec.EXACTLY ? MeasureSpec.getSize(w) - pw : -1);
        fill(true);
        sizes(tall, false, MeasureSpec.getMode(h) == MeasureSpec.EXACTLY ? MeasureSpec.getSize(h) - ph : -1);
        fill(false);
        setMeasuredDimension(resolveSize(Math.max(sum(wide, 0, wide.length) + pw, getSuggestedMinimumWidth()), w), resolveSize(Math.max(sum(tall, 0, tall.length) + ph, getSuggestedMinimumHeight()), h));
    }

    /** Measures again what is to fill its cells, or no longer fits. */
    private void fill(boolean across) {
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            Spec s = across ? p.columnSpec : p.rowSpec;
            int room = Math.max(0, (across ? sum(wide, p.column, s.size) : sum(tall, p.row, s.size)) - margins(p, across)), has = across ? v.getMeasuredWidth() : v.getMeasuredHeight();
            boolean fills = s.align == FILL || (across ? p.width : p.height) == LayoutParams.MATCH_PARENT || (across ? p.width : p.height) == 0 && s.weight > 0;
            if (room == has || !fills && has < room) continue;
            int one = MeasureSpec.makeMeasureSpec(room, MeasureSpec.EXACTLY);
            int none = p.height >= 0 ? MeasureSpec.makeMeasureSpec(p.height, MeasureSpec.EXACTLY) : MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
            v.measure(across ? one : MeasureSpec.makeMeasureSpec(v.getMeasuredWidth(), MeasureSpec.EXACTLY), across ? none : one);
        }
    }

    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            int w = v.getMeasuredWidth(), h = v.getMeasuredHeight();
            int x = getPaddingLeft() + sum(wide, 0, p.column) + margin(p, 0) + p.columnSpec.align.at(sum(wide, p.column, p.columnSpec.size) - margins(p, true), w);
            int y = getPaddingTop() + sum(tall, 0, p.row) + margin(p, 1);
            if (p.rowSpec.align == BASELINE || p.rowSpec.align == OWN) y += down(p, v);
            else y += p.rowSpec.align.at(sum(tall, p.row, p.rowSpec.size) - margins(p, false), h);
            v.layout(x, y, x + w, y + h);
        }
    }

    /** Puts the first lines of a row on one line. */
    private int down(LayoutParams p, View v) {
        if (v.getBaseline() < 0) return 0;
        int most = 0;
        for (int i = 0; i < getChildCount(); i++) {
            LayoutParams o = (LayoutParams) getChildAt(i).getLayoutParams();
            if (getChildAt(i).getVisibility() != GONE && o.row == p.row && o.rowSpec.align == p.rowSpec.align) most = Math.max(most, getChildAt(i).getBaseline());
        }
        return Math.max(0, Math.min(most - v.getBaseline(), sum(tall, p.row, p.rowSpec.size) - margins(p, false) - v.getMeasuredHeight()));
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.GridLayout";
    }
}

package android.view.animation;

import android.content.Context;
import android.util.AttributeSet;
import opti.Attrs;

public class GridLayoutAnimationController extends LayoutAnimationController {
    public static final int DIRECTION_LEFT_TO_RIGHT = 0, DIRECTION_RIGHT_TO_LEFT = 1, DIRECTION_TOP_TO_BOTTOM = 0, DIRECTION_BOTTOM_TO_TOP = 2, DIRECTION_HORIZONTAL_MASK = 1, DIRECTION_VERTICAL_MASK = 2;
    public static final int PRIORITY_NONE = 0, PRIORITY_COLUMN = 1, PRIORITY_ROW = 2;

    public static class AnimationParameters extends LayoutAnimationController.AnimationParameters {
        public int column, row, columnsCount, rowsCount;
    }

    private float columnDelay, rowDelay;
    private int direction, priority;

    public GridLayoutAnimationController(Context c, AttributeSet set) {
        super(c, set);
        Attrs a = Attrs.of(c, set, 0, 0);
        columnDelay = a.real("columnDelay", 0);
        rowDelay = a.real("rowDelay", 0);
        direction = a.num("direction", 0);
        priority = a.num("directionPriority", PRIORITY_NONE);
        setDelay(Math.max(columnDelay, rowDelay));
    }

    public GridLayoutAnimationController(Animation a) {
        this(a, 0.5f, 0.5f);
    }

    public GridLayoutAnimationController(Animation a, float columnDelay, float rowDelay) {
        super(a, Math.max(columnDelay, rowDelay));
        this.columnDelay = columnDelay;
        this.rowDelay = rowDelay;
    }

    public float getColumnDelay() {
        return columnDelay;
    }

    public void setColumnDelay(float f) {
        columnDelay = f;
    }

    public float getRowDelay() {
        return rowDelay;
    }

    public void setRowDelay(float f) {
        rowDelay = f;
    }

    public int getDirection() {
        return direction;
    }

    public void setDirection(int d) {
        direction = d;
    }

    public int getDirectionPriority() {
        return priority;
    }

    public void setDirectionPriority(int p) {
        priority = p;
    }
}

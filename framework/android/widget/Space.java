package android.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.View;

public final class Space extends View {
    public Space(Context c) {
        this(c, null);
    }

    public Space(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public Space(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public Space(Context c, AttributeSet a, int attr, int style) {
        super(c, a, attr, style);
        if (getVisibility() == VISIBLE) setVisibility(INVISIBLE);
    }

    public void draw(Canvas c) {}

    protected void onMeasure(int w, int h) {
        setMeasuredDimension(resolveSize(getSuggestedMinimumWidth(), w), resolveSize(getSuggestedMinimumHeight(), h));
    }
}

package android.text.method;

import android.graphics.Rect;
import android.view.View;

public abstract class ReplacementTransformationMethod implements TransformationMethod {
    protected abstract char[] getOriginal();
    protected abstract char[] getReplacement();

    public CharSequence getTransformation(CharSequence s, View v) {
        String t = s.toString();
        for (int i = 0; i < getOriginal().length; i++) t = t.replace(getOriginal()[i], getReplacement()[i]);
        return t.equals(s.toString()) ? s : t;
    }

    public void onFocusChanged(View v, CharSequence s, boolean on, int direction, Rect before) {}
}

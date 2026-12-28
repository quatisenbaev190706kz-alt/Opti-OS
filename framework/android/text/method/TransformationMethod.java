package android.text.method;

import android.graphics.Rect;
import android.view.View;

public interface TransformationMethod {
    CharSequence getTransformation(CharSequence s, View v);
    void onFocusChanged(View v, CharSequence s, boolean on, int direction, Rect before);
}

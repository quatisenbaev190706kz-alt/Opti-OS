package android.text.method;

import android.graphics.Rect;
import android.view.View;

public class PasswordTransformationMethod implements TransformationMethod {
    private static final PasswordTransformationMethod INSTANCE = new PasswordTransformationMethod();

    public static PasswordTransformationMethod getInstance() {
        return INSTANCE;
    }

    public CharSequence getTransformation(CharSequence s, View v) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) b.append('•');
        return b.toString();
    }

    public void onFocusChanged(View v, CharSequence s, boolean on, int direction, Rect before) {}
}

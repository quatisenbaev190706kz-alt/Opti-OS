package android.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.text.Editable;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.inputmethod.EditorInfo;
import opti.Attrs;
import opti.Host;
import opti.Theme;

public class EditText extends TextView {
    /** Edits through the Editable an app holds show up like typed ones. */
    private class Buffer extends SpannableStringBuilder {
        public Editable replace(int from, int to, CharSequence s) {
            int n = to - from;
            if (n == 0 && s.length() == 0) return this;
            tell(0, this, from, n, s.length());
            super.replace(from, to, s);
            if (cursor >= to) cursor += s.length() - n;
            else if (cursor > from) cursor = from + s.length();
            changed();
            tell(1, this, from, n, s.length());
            tell(2, this, 0, 0, 0);
            return this;
        }
    }

    private Buffer buffer;
    private int cursor, type = InputType.TYPE_CLASS_TEXT, maxLength = Integer.MAX_VALUE;
    private OnEditorActionListener onAction;
    private int action = EditorInfo.IME_ACTION_UNSPECIFIED;

    public EditText(Context c) {
        this(c, null);
    }

    public EditText(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public EditText(Context c, AttributeSet set, int style) {
        super(c, set, style);
        setClickable(true);
        setFocusable(true);
        Attrs a = set instanceof Attrs ? (Attrs) set : null;
        if (a == null || !a.has("textSize")) setTextSize(17);
        if (a == null || !a.has("gravity")) setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        if (a == null || !a.has("background")) {
            int l = getPaddingLeft(), t = getPaddingTop(), r = getPaddingRight(), b = getPaddingBottom();
            setBackground(new Line());
            if (l + t + r + b == 0) setPadding(Theme.px(4), Theme.px(10), Theme.px(4), Theme.px(12));
            else setPadding(l, t, r, b);
        }
        if (a != null) {
            maxLength = a.num("maxLength", maxLength);
            action = a.num("imeOptions", 0) & 0xff;
            if (a.has("inputType")) setInputType(a.num("inputType", type));
        }
        String s = text.toString();
        text = "";
        setText(s);
    }

    private class Line extends opti.Face {
        Line() {
            super(0);
        }

        public void draw(Canvas c) {
            Rect r = getBounds();
            float h = isFocused() ? Theme.dp(2) : Theme.dp(1), y = r.bottom - Theme.dp(6);
            android.graphics.Paint p = new android.graphics.Paint();
            p.setColor(isFocused() ? Theme.ACCENT : Theme.LINE);
            c.drawRect(r.left, y - h, r.right, y, p);
        }
    }

    public void setInputType(int t) {
        type = t;
        singleLine |= (t & InputType.TYPE_MASK_CLASS) != InputType.TYPE_CLASS_TEXT || (t & InputType.TYPE_TEXT_FLAG_MULTI_LINE) == 0;
        changed();
    }

    public int getInputType() {
        return type;
    }

    public void setImeOptions(int o) {
        action = o & 0xff;
    }

    public void setOnEditorActionListener(OnEditorActionListener l) {
        onAction = l;
    }

    public Editable getText() {
        return buffer;
    }

    public void setText(CharSequence s, BufferType t) {
        if (buffer == null) buffer = new Buffer();
        text = buffer;
        buffer.replace(0, buffer.length(), s == null ? "" : s.toString());
        cursor = Math.min(cursor, buffer.length());
    }

    public void append(CharSequence s) {
        buffer.append(s);
        cursor = buffer.length();
    }

    // No selecting ranges yet: the selection is the cursor.
    public void setSelection(int at) {
        if (at < 0 || at > buffer.length()) throw new IndexOutOfBoundsException("setSelection (" + at + ") ends beyond length " + buffer.length());
        cursor = at;
        invalidate();
    }

    public void setSelection(int from, int to) {
        setSelection(to);
    }

    public int getSelectionStart() {
        return cursor;
    }

    public int getSelectionEnd() {
        return cursor;
    }

    public void selectAll() {
        cursor = buffer.length();
    }

    private boolean password() {
        int c = type & InputType.TYPE_MASK_CLASS, v = type & InputType.TYPE_MASK_VARIATION;
        return c == InputType.TYPE_CLASS_TEXT && (v == 0x80 || v == 0xe0) || c == InputType.TYPE_CLASS_NUMBER && v == 0x10;
    }

    String visible() {
        if (text.length() == 0 || !password()) return super.visible();
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < text.length(); i++) b.append('•');
        return b.toString();
    }

    public boolean onCheckIsTextEditor() {
        return true;
    }

    private boolean fits(char c) {
        switch (type & InputType.TYPE_MASK_CLASS) {
            case InputType.TYPE_CLASS_NUMBER:
                return Character.isDigit(c) || c == '-' && (type & InputType.TYPE_NUMBER_FLAG_SIGNED) != 0 && cursor == 0
                    || c == '.' && (type & InputType.TYPE_NUMBER_FLAG_DECIMAL) != 0 && buffer.toString().indexOf('.') < 0;
            case InputType.TYPE_CLASS_PHONE:
                return Character.isDigit(c) || "+-()*# ".indexOf(c) >= 0;
        }
        return true;
    }

    public boolean opti$typed(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length() && buffer.length() + b.length() < maxLength; i++) if (fits(s.charAt(i))) b.append(s.charAt(i));
        buffer.insert(cursor, b.toString());
        return true;
    }

    public boolean onKeyDown(int code, KeyEvent e) {
        switch (code) {
            case KeyEvent.KEYCODE_ENTER:
                if (!singleLine) return opti$typed("\n");
                if (onAction != null && onAction.onEditorAction(this, action == 0 ? EditorInfo.IME_ACTION_DONE : action, e)) return true;
                Host.keyboard(false);
                return true;
            case KeyEvent.KEYCODE_DEL:
                if (cursor == 0) return true;
                boolean pair = cursor > 1 && Character.isLowSurrogate(buffer.charAt(cursor - 1));
                buffer.delete(cursor - (pair ? 2 : 1), cursor);
                return true;
            case KeyEvent.KEYCODE_FORWARD_DEL:
                if (cursor < buffer.length()) buffer.delete(cursor, cursor + 1);
                return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (cursor > 0) setSelection(cursor - 1);
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (cursor < buffer.length()) setSelection(cursor + 1);
                return true;
        }
        return super.onKeyDown(code, e);
    }

    public boolean onTouchEvent(MotionEvent e) {
        boolean r = super.onTouchEvent(e);
        if (e.getAction() == MotionEvent.ACTION_UP && isEnabled()) {
            requestFocus();
            Host.keyboard(true);
            cursor = offsetAt(e.getX() + getScrollX(), e.getY() + getScrollY());
            invalidate();
        }
        return r;
    }

    private int offsetAt(float x, float y) {
        if (text.length() == 0 || shown == null) return 0;
        int i = Math.max(0, Math.min(lines.length / 2 - 1, (int) ((y - textTop()) / lineHeight())));
        int at = lines[i * 2], end = lines[i * 2 + 1];
        float left = lineLeft(i), last = 0;
        for (; at < end; at++) {
            float w = paint.measureText(shown.substring(lines[i * 2], at + 1));
            if (x < left + (last + w) / 2) break;
            last = w;
        }
        return at;
    }

    /** Line of the cursor. */
    private int row() {
        int i = 0;
        while (i + 1 < lines.length / 2 && lines[i * 2 + 2] <= cursor) i++;
        return i;
    }

    protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (!isFocused() || !isEnabled()) {
            if (singleLine && getScrollX() != 0) scrollTo(0, 0);
            return;
        }
        int i = text.length() == 0 ? 0 : row();
        float x = lineLeft(i), y = textTop() + i * lineHeight();
        if (text.length() > 0) x += paint.measureText(shown.substring(lines[i * 2], Math.max(lines[i * 2], Math.min(cursor, shown.length()))));
        paint.setColor(Theme.ACCENT);
        c.drawRect(x - Theme.dp(1), y, x + Theme.dp(1), y + paint.getFontSpacing(), paint);
        // Keep the cursor in sight.
        int sx = getScrollX(), w = getWidth() - getPaddingRight();
        if (singleLine && x > sx + w) scrollTo(Math.round(x - w), 0);
        else if (singleLine && x < sx + getPaddingLeft()) scrollTo(Math.max(0, Math.round(x - getPaddingLeft())), 0);
        int sy = getScrollY(), h = getHeight() - getPaddingBottom();
        float bottom = y + lineHeight();
        if (!singleLine && bottom > sy + h) scrollTo(0, Math.round(bottom - h));
        else if (!singleLine && y < sy + getPaddingTop()) scrollTo(0, Math.max(0, Math.round(y - getPaddingTop())));
    }
}

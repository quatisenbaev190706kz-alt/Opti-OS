package android.widget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import java.util.ArrayList;
import opti.Attrs;
import opti.Native;
import opti.Theme;

public class TextView extends View {
    public enum BufferType { NORMAL, SPANNABLE, EDITABLE }

    public interface OnEditorActionListener {
        boolean onEditorAction(TextView v, int action, KeyEvent e);
    }

    final TextPaint paint = new TextPaint();
    CharSequence text = "";
    private CharSequence hint = "";
    /** The app chose the colour: then it also decides what a disabled text looks like. */
    private boolean colored;
    private int color = Theme.TEXT, hintColor = Theme.FAINT, gravity = Gravity.TOP | Gravity.LEFT;
    private int maxLines = Integer.MAX_VALUE, minLines = 1;
    boolean singleLine;
    private boolean allCaps;
    private float spacingAdd, spacingBy = 1;
    TextUtils.TruncateAt ellipsize;
    private final ArrayList<TextWatcher> watchers = new ArrayList<TextWatcher>();
    // The broken text: what is shown, and where its lines start and end.
    String shown;
    int[] lines = {0, 0};
    private int brokenFor = -1;

    public TextView(Context c) {
        this(c, null);
    }

    public TextView(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public TextView(Context c, AttributeSet set, int style) {
        super(c, set, style);
        paint.setTextSize(Theme.dp(14));
        if (!(set instanceof Attrs)) return;
        Attrs a = (Attrs) set;
        paint.setTextSize(a.real("textSize", paint.getTextSize()));
        color = a.color("textColor", color);
        colored = a.has("textColor");
        hintColor = a.color("textColorHint", hintColor);
        gravity = a.num("gravity", gravity);
        String family = a.str("fontFamily");
        int face = a.num("typeface", 0), bold = a.num("textStyle", 0);
        if (face == 3) paint.setTypeface(Typeface.MONOSPACE);
        else if (family != null || bold != 0) paint.setTypeface(Typeface.create(family, bold));
        allCaps = a.bool("textAllCaps", false);
        singleLine = a.bool("singleLine", false);
        maxLines = a.num("maxLines", a.num("lines", maxLines));
        minLines = a.num("minLines", a.num("lines", 1));
        spacingAdd = a.real("lineSpacingExtra", 0);
        spacingBy = a.real("lineSpacingMultiplier", 1);
        int e = a.num("ellipsize", 0);
        if (e > 0) ellipsize = TextUtils.TruncateAt.values()[e - 1];
        if (a.has("hint")) hint = a.str("hint");
        if (a.has("text") && a.str("text") != null) text = a.str("text");
    }

    // --- text ---

    public CharSequence getText() {
        return text;
    }

    public int length() {
        return text.length();
    }

    public final void setText(CharSequence s) {
        setText(s, BufferType.NORMAL);
    }

    public final void setText(int id) {
        setText(getResources().getString(id));
    }

    public void setText(CharSequence s, BufferType type) {
        if (s == null) s = "";
        int before = text.length();
        CharSequence old = text;
        tell(0, old, 0, before, s.length());
        text = s instanceof Editable ? s.toString() : s;
        changed();
        tell(1, text, 0, before, s.length());
        if (!watchers.isEmpty()) tell(2, new SpannableStringBuilder(text), 0, 0, 0);
    }

    public void append(CharSequence s) {
        setText(text.toString() + s);
    }

    final void changed() {
        shown = null;
        requestLayout();
    }

    final void tell(int step, CharSequence s, int at, int before, int after) {
        for (TextWatcher w : new ArrayList<TextWatcher>(watchers)) {
            if (step == 0) w.beforeTextChanged(s, at, before, after);
            else if (step == 1) w.onTextChanged(s, at, before, after);
            else w.afterTextChanged((Editable) s);
        }
    }

    public void addTextChangedListener(TextWatcher w) {
        watchers.add(w);
    }

    public void removeTextChangedListener(TextWatcher w) {
        watchers.remove(w);
    }

    public CharSequence getHint() {
        return hint;
    }

    public final void setHint(CharSequence s) {
        hint = s == null ? "" : s;
        changed();
    }

    public final void setHint(int id) {
        setHint(getResources().getString(id));
    }

    // --- looks ---

    public void setTextSize(float sp) {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
    }

    public void setTextSize(int unit, float v) {
        paint.setTextSize(TypedValue.applyDimension(unit, v, getResources().getDisplayMetrics()));
        changed();
    }

    public float getTextSize() {
        return paint.getTextSize();
    }

    public void setTextColor(int c) {
        color = c;
        colored = true;
        invalidate();
    }

    public void setTextColor(ColorStateList c) {
        setTextColor(c.getDefaultColor());
    }

    public final int getCurrentTextColor() {
        return color;
    }

    public final void setHintTextColor(int c) {
        hintColor = c;
        invalidate();
    }

    public void setTypeface(Typeface t) {
        paint.setTypeface(t);
        changed();
    }

    public void setTypeface(Typeface t, int style) {
        setTypeface(Typeface.create(t, style));
    }

    public Typeface getTypeface() {
        return paint.getTypeface();
    }

    public TextPaint getPaint() {
        return paint;
    }

    public void setGravity(int g) {
        gravity = g;
        invalidate();
    }

    public int getGravity() {
        return gravity;
    }

    public void setTextAlignment(int a) {
        if (a == TEXT_ALIGNMENT_CENTER) setGravity(gravity & Gravity.VERTICAL_GRAVITY_MASK | Gravity.CENTER_HORIZONTAL);
    }

    public void setAllCaps(boolean on) {
        allCaps = on;
        changed();
    }

    public void setSingleLine() {
        setSingleLine(true);
    }

    public void setSingleLine(boolean on) {
        singleLine = on;
        changed();
    }

    public void setMaxLines(int n) {
        maxLines = n;
        changed();
    }

    public void setMinLines(int n) {
        minLines = n;
        changed();
    }

    public void setLines(int n) {
        minLines = maxLines = n;
        changed();
    }

    public void setLineSpacing(float add, float by) {
        spacingAdd = add;
        spacingBy = by;
        changed();
    }

    public void setEllipsize(TextUtils.TruncateAt t) {
        ellipsize = t;
        changed();
    }

    public void setPaintFlags(int f) {
        paint.setFlags(f);
    }

    public int getPaintFlags() {
        return paint.getFlags();
    }

    public void setShadowLayer(float r, float dx, float dy, int c) {}
    public void setIncludeFontPadding(boolean on) {}
    public void setTextIsSelectable(boolean on) {}

    // --- lines ---

    /** The text as it appears, for instance dots for a password. */
    String visible() {
        String s = text.length() == 0 ? hint.toString() : text.toString();
        return allCaps ? s.toUpperCase() : s;
    }

    int wrapWidth(int room) {
        return singleLine ? 1 << 20 : room;
    }

    final void lay(int room) {
        int w = wrapWidth(room);
        if (shown != null && brokenFor == room) return;
        brokenFor = room;
        shown = visible();
        if (singleLine) shown = shown.replace('\n', ' ');
        lines = Native.wrap(shown, paint.getTextSize(), paint.opti$font(), Math.max(1, w));
        boolean end = ellipsize == TextUtils.TruncateAt.END || ellipsize == TextUtils.TruncateAt.MARQUEE;
        int n = lines.length / 2;
        boolean cut = n > maxLines;
        if (cut) {
            n = maxLines;
            lines = java.util.Arrays.copyOf(lines, n * 2);
        }
        if (!end || n == 0) return;
        // The last visible line, made to end in an ellipsis if text is missing.
        int from = lines[n * 2 - 2], to = lines[n * 2 - 1];
        if (!cut && paint.measureText(shown.substring(from, to)) <= room) return;
        while (to > from && paint.measureText(shown.substring(from, to) + "…") > room) to--;
        shown = shown.substring(0, to) + "…";
        lines[n * 2 - 1] = to + 1;
    }

    public int getLineCount() {
        return lines.length / 2;
    }

    final float lineHeight() {
        return paint.getFontSpacing() * spacingBy + spacingAdd;
    }

    public int getLineHeight() {
        return Math.round(lineHeight());
    }

    final float lineWidth(int i) {
        return paint.measureText(shown.substring(lines[i * 2], lines[i * 2 + 1]));
    }

    /** Extra room on the left and right for what a subclass draws beside the text. */
    int extraLeft() {
        return 0;
    }

    int extraRight() {
        return 0;
    }

    int extraHeight() {
        return 0;
    }

    protected void onMeasure(int w, int h) {
        int pw = getPaddingLeft() + getPaddingRight() + extraLeft() + extraRight();
        boolean free = MeasureSpec.getMode(w) == MeasureSpec.UNSPECIFIED;
        lay(free ? 1 << 20 : Math.max(0, MeasureSpec.getSize(w) - pw));
        float wide = 0;
        for (int i = 0; i < lines.length / 2; i++) wide = Math.max(wide, lineWidth(i));
        int tall = Math.round(Math.max(minLines, lines.length / 2) * lineHeight() - spacingAdd);
        int mh = Math.max(tall, extraHeight()) + getPaddingTop() + getPaddingBottom();
        int mw = (int) Math.ceil(wide) + pw;
        setMeasuredDimension(resolveSize(Math.max(mw, getSuggestedMinimumWidth()), w), resolveSize(Math.max(mh, getSuggestedMinimumHeight()), h));
    }

    /** Where the first line starts. */
    final float textTop() {
        float room = getHeight() - getPaddingTop() - getPaddingBottom(), tall = lines.length / 2 * lineHeight() - spacingAdd;
        int g = Gravity.vertical(gravity);
        return getPaddingTop() + (g == 1 ? Math.max(0, (room - tall) / 2) : g == 5 ? Math.max(0, room - tall) : 0);
    }

    final float lineLeft(int i) {
        int g = Gravity.horizontal(gravity);
        float x = getPaddingLeft() + extraLeft(), room = getWidth() - x - getPaddingRight() - extraRight();
        if (g != 1 && g != 5) return x;
        float d = room - lineWidth(i);
        return x + Math.max(0, g == 1 ? d / 2 : d);
    }

    protected void onDraw(Canvas c) {
        lay(Math.max(0, getWidth() - getPaddingLeft() - getPaddingRight() - extraLeft() - extraRight()));
        int k = text.length() == 0 ? hintColor : color;
        paint.setColor(isEnabled() || colored ? k : k & 0xffffff | (k >>> 24) * 2 / 5 << 24);
        paint.setStyle(Paint.Style.FILL);
        float y = textTop() - paint.ascent(), step = lineHeight();
        for (int i = 0; i < lines.length / 2; i++, y += step) {
            if (lines[i * 2 + 1] > lines[i * 2]) c.drawText(shown.substring(lines[i * 2], lines[i * 2 + 1]), lineLeft(i), y, paint);
        }
    }
}

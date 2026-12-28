package android.widget;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Parcelable;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.Layout;
import android.text.NoCopySpan;
import android.text.Selection;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.SpannedString;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.method.ArrowKeyMovementMethod;
import android.text.method.DateTimeKeyListener;
import android.text.method.DialerKeyListener;
import android.text.method.DigitsKeyListener;
import android.text.method.KeyListener;
import android.text.method.LinkMovementMethod;
import android.text.method.MovementMethod;
import android.text.method.PasswordTransformationMethod;
import android.text.method.SingleLineTransformationMethod;
import android.text.method.TextKeyListener;
import android.text.method.TransformationMethod;
import android.text.style.URLSpan;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.ActionMode;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewTreeObserver;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import java.util.ArrayList;
import java.util.Locale;
import opti.Attrs;
import opti.Drawables;
import opti.Host;
import opti.Theme;

/** Text, and everything about editing it; EditText only turns that on. */
public class TextView extends View implements ViewTreeObserver.OnPreDrawListener {
    public enum BufferType { NORMAL, SPANNABLE, EDITABLE }

    public interface OnEditorActionListener {
        boolean onEditorAction(TextView v, int action, KeyEvent e);
    }

    public static class SavedState extends BaseSavedState {
        CharSequence text;
        int from = -1, to = -1;

        SavedState(Parcelable above) {
            super(above);
        }
    }

    /** Edits through the Editable an application holds show up like typed ones. */
    private final class Buffer extends SpannableStringBuilder {
        Buffer(CharSequence s) {
            super(s);
        }

        protected void opti$edit(int step, int at, int gone, int come) {
            super.opti$edit(step, at, gone, come);
            if (text != this) return;
            if (step == 1) changed();
            tell(step, this, at, gone, come);
        }

        public void setSpan(Object o, int from, int to, int flags) {
            super.setSpan(o, from, to, flags);
            if (text == this) marked(o);
        }

        public void removeSpan(Object o) {
            super.removeSpan(o);
            if (text == this) marked(o);
        }
    }

    private final class Marked extends SpannableString {
        Marked(CharSequence s) {
            super(s);
        }

        public void setSpan(Object o, int from, int to, int flags) {
            super.setSpan(o, from, to, flags);
            if (text == this) marked(o);
        }

        public void removeSpan(Object o) {
            super.removeSpan(o);
            if (text == this) marked(o);
        }
    }

    private static final int WIDE = 1 << 20;
    private static final InputFilter[] NO_FILTERS = {};

    private final TextPaint paint = new TextPaint();
    private CharSequence text = "", hint;
    private Layout layout;
    /** The room the layout was made for; it may have been narrowed since. */
    private int asked = -1;
    private ColorStateList colors, hintColors, linkColors;
    /** Whether the application chose the colour: then it also says what a disabled text looks like. */
    private boolean colored;
    private int gravity = Gravity.TOP | Gravity.LEFT;
    private int minLines, maxLines = Integer.MAX_VALUE, minTall = -1, maxTall = Integer.MAX_VALUE, minWide = -1, maxWide = Integer.MAX_VALUE;
    private int minEms = -1, maxEms = -1;
    private boolean single, scrolls, allCaps;
    private float spacingAdd, spacingBy = 1;
    private TextUtils.TruncateAt ellipsize;
    private final Drawable[] beside = new Drawable[4];
    private int gap;
    private ColorStateList besideTint;
    private final ArrayList<TextWatcher> watchers = new ArrayList<TextWatcher>();
    private TransformationMethod transformation;
    private MovementMethod movement;
    private KeyListener keys;
    private InputFilter[] filters = NO_FILTERS;
    private int autoLink, highlight;
    private boolean linksClickable = true, selectable, cursorVisible = true, selectOnFocus, freezes;
    private int type, options, actionId;
    private CharSequence actionLabel;
    private String privateOptions;
    private OnEditorActionListener onAction;
    private ActionMode.Callback selectionCallback, insertionCallback;
    private ActionMode mode;
    private CharSequence error;
    private PopupWindow errorPopup;
    private float downX, downY, lastX, lastY;
    private boolean dragging, selecting;

    public TextView(Context c) {
        this(c, null);
    }

    public TextView(Context c, AttributeSet a) {
        this(c, a, android.R.attr.textViewStyle);
    }

    public TextView(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public TextView(Context c, AttributeSet set, int attr, int style) {
        super(c, set, attr, style);
        Theme t = Theme.of(c);
        paint.setTextSize(Theme.sp(14));
        highlight = t.accent & 0xffffff | 0x50000000;
        linkColors = ColorStateList.valueOf(t.accent);
        hintColors = ColorStateList.valueOf(t.faint);
        paint.linkColor = t.accent;
        Attrs a = opti$attrs;
        CharSequence s = "";
        BufferType buffer = BufferType.NORMAL;
        if (a != null) {
            if (a.ref("textAppearance") != 0) appearance(Attrs.style(c, a.ref("textAppearance")));
            appearance(a);
            gravity = a.num("gravity", gravity);
            single = a.bool("singleLine", false);
            scrolls = a.bool("scrollHorizontally", false);
            maxLines = a.num("maxLines", a.num("lines", maxLines));
            minLines = a.num("minLines", a.num("lines", 0));
            minWide = a.px("minWidth", a.px("width", -1));
            maxWide = a.px("maxWidth", a.px("width", maxWide));
            minTall = a.px("minHeight", a.px("height", -1));
            maxTall = a.px("maxHeight", a.px("height", maxTall));
            minEms = a.num("minEms", a.num("ems", -1));
            maxEms = a.num("maxEms", a.num("ems", -1));
            spacingAdd = a.real("lineSpacingExtra", 0);
            spacingBy = a.real("lineSpacingMultiplier", 1);
            int e = a.num("ellipsize", 0);
            if (e > 0) ellipsize = TextUtils.TruncateAt.values()[e - 1];
            beside[0] = Drawables.get(a, a.has("drawableStart") ? "drawableStart" : "drawableLeft");
            beside[1] = Drawables.get(a, "drawableTop");
            beside[2] = Drawables.get(a, a.has("drawableEnd") ? "drawableEnd" : "drawableRight");
            beside[3] = Drawables.get(a, "drawableBottom");
            besideTint = a.colors("drawableTint");
            gap = a.px("drawablePadding", 0);
            for (Drawable d : beside) if (d != null) own(d);
            autoLink = a.num("autoLink", 0);
            linksClickable = a.bool("linksClickable", true);
            selectable = a.bool("textIsSelectable", false);
            selectOnFocus = a.bool("selectAllOnFocus", false);
            cursorVisible = a.bool("cursorVisible", true);
            freezes = a.bool("freezesText", false);
            options = a.num("imeOptions", 0);
            actionLabel = a.str("imeActionLabel");
            actionId = a.num("imeActionId", 0);
            privateOptions = a.str("privateImeOptions");
            if (a.has("hint")) hint = words(a, "hint");
            if (a.has("text")) s = words(a, "text");
            buffer = BufferType.values()[a.num("bufferType", 0)];
            if (a.has("maxLength")) filters = new InputFilter[] {new InputFilter.LengthFilter(a.num("maxLength", 0))};
        }
        boolean edits = a == null || !a.has("editable") ? getDefaultEditable() : a.bool("editable", false);
        if (a != null) {
            int num = a.num("numeric", 0);
            if (a.has("inputType")) setType(a.num("inputType", 0));
            else if (a.has("digits")) keys = null;
            else if (num != 0) setType(InputType.TYPE_CLASS_NUMBER | ((num & 2) != 0 ? InputType.TYPE_NUMBER_FLAG_SIGNED : 0) | ((num & 4) != 0 ? InputType.TYPE_NUMBER_FLAG_DECIMAL : 0));
            else if (a.bool("phoneNumber", false)) setType(InputType.TYPE_CLASS_PHONE);
            else if (a.bool("password", false)) setType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            if (a.str("digits") != null) {
                keys = DigitsKeyListener.getInstance(a.str("digits"));
                if (type == 0) type = InputType.TYPE_CLASS_TEXT;
            }
        }
        if (edits && keys == null) {
            type = InputType.TYPE_CLASS_TEXT | (single ? 0 : InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            keys = TextKeyListener.getInstance();
        }
        // Without a say in it, a field for typing has one line only if its type is for one line.
        if (a != null && keys != null && !a.has("singleLine") && a.has("inputType")) single = !multi(type);
        if (single && transformation == null) transformation = SingleLineTransformationMethod.getInstance();
        movement = getDefaultMovementMethod();
        if (movement == null && (keys != null || selectable)) movement = ArrowKeyMovementMethod.getInstance();
        if (keys != null || selectable) {
            if (!opti$says("focusable")) setFocusable(true);
            if (!opti$says("focusableInTouchMode") && isFocusable()) setFocusableInTouchMode(true);
            if (!opti$says("clickable")) setClickable(true);
            if (!opti$says("longClickable")) setLongClickable(true);
        }
        if (edits) buffer = BufferType.EDITABLE;
        setText(s, buffer);
    }

    private CharSequence words(Attrs a, String name) {
        String v = a.raw(name);
        int from = v == null ? 0 : Attrs.source(v);
        return from != 0 && v.charAt(0) != 'r' ? getResources().getText(from) : a.str(name) == null ? "" : a.str(name);
    }

    /** What a text appearance and the attributes of the view have in common. */
    private void appearance(Attrs a) {
        if (a == null) return;
        if (a.has("textSize")) paint.setTextSize(a.real("textSize", paint.getTextSize()));
        if (a.colors("textColor") != null) {
            colors = a.colors("textColor");
            colored = true;
        }
        if (a.colors("textColorHint") != null) hintColors = a.colors("textColorHint");
        if (a.colors("textColorLink") != null) setLinkTextColor(a.colors("textColorLink"));
        if (a.has("textColorHighlight")) highlight = a.color("textColorHighlight", highlight);
        String family = a.str("fontFamily");
        int face = a.num("typeface", 0), style = a.num("textStyle", -1);
        if (face > 0 || family != null) {
            Typeface t = family != null ? Typeface.create(family, Math.max(0, style)) : Typeface.create(face == 3 ? Typeface.MONOSPACE : face == 2 ? Typeface.SERIF : Typeface.SANS_SERIF, Math.max(0, style));
            paint.setTypeface(t);
        } else if (style >= 0) {
            paint.setTypeface(Typeface.create(paint.getTypeface(), style));
        }
        if (a.has("textAllCaps")) allCaps = a.bool("textAllCaps", false);
        if (a.has("letterSpacing")) paint.setLetterSpacing(a.real("letterSpacing", 0));
        if (a.has("textScaleX")) paint.setTextScaleX(a.real("textScaleX", 1));
        if (a.has("shadowRadius")) paint.setShadowLayer(a.real("shadowRadius", 0), a.real("shadowDx", 0), a.real("shadowDy", 0), a.color("shadowColor", 0));
    }

    protected boolean getDefaultEditable() {
        return false;
    }

    protected MovementMethod getDefaultMovementMethod() {
        return null;
    }

    // --- text ---

    public CharSequence getText() {
        return text;
    }

    public int length() {
        return text.length();
    }

    public Editable getEditableText() {
        return text instanceof Editable ? (Editable) text : null;
    }

    public final void setText(CharSequence s) {
        setText(s, BufferType.NORMAL);
    }

    public final void setText(int id) {
        setText(getResources().getText(id));
    }

    public final void setText(int id, BufferType b) {
        setText(getResources().getText(id), b);
    }

    public final void setText(char[] s, int from, int n) {
        setText(new String(s, from, n));
    }

    public void setText(CharSequence s, BufferType b) {
        if (s == null) s = "";
        for (InputFilter f : filters) {
            CharSequence r = f.filter(s, 0, s.length(), new SpannedString(""), 0, 0);
            if (r != null) s = r;
        }
        CharSequence old = text;
        int before = old.length();
        tell(0, old, 0, before, s.length());
        boolean links = false;
        if (keys != null || b == BufferType.EDITABLE) {
            Buffer e = new Buffer(s);
            e.setFilters(all());
            Selection.setSelection(e, 0);
            text = e;
        } else if (autoLink != 0 && s.length() > 0) {
            Marked m = new Marked(s);
            links = android.text.util.Linkify.addLinks(m, autoLink);
            text = m;
        } else if (b == BufferType.SPANNABLE || movement != null || selectable) {
            text = new Marked(s);
        } else {
            text = s instanceof Spanned ? new SpannedString(s) : s.toString();
        }
        if (links && linksClickable && movement == null) movement = LinkMovementMethod.getInstance();
        if (movement != null && text instanceof Spannable) movement.initialize(this, (Spannable) text);
        endMode();
        changed();
        tell(1, text, 0, before, s.length());
        if (!watchers.isEmpty()) tell(2, text instanceof Editable ? text : new SpannableStringBuilder(text), 0, 0, 0);
    }

    public final void setTextKeepState(CharSequence s) {
        setTextKeepState(s, BufferType.NORMAL);
    }

    public final void setTextKeepState(CharSequence s, BufferType b) {
        int from = getSelectionStart(), to = getSelectionEnd();
        setText(s, b);
        if (from >= 0 && text instanceof Spannable) Selection.setSelection((Spannable) text, Math.min(from, text.length()), Math.min(to, text.length()));
    }

    public final void append(CharSequence s) {
        append(s, 0, s.length());
    }

    public void append(CharSequence s, int from, int to) {
        if (!(text instanceof Editable)) setText(text, BufferType.EDITABLE);
        ((Editable) text).append(s, from, to);
    }

    /** With the rules of the key listener after those of the application. */
    private InputFilter[] all() {
        if (!(keys instanceof InputFilter)) return filters;
        InputFilter[] l = new InputFilter[filters.length + 1];
        System.arraycopy(filters, 0, l, 0, filters.length);
        l[filters.length] = (InputFilter) keys;
        return l;
    }

    public void setFilters(InputFilter[] f) {
        if (f == null) throw new IllegalArgumentException();
        filters = f;
        if (text instanceof Editable) ((Editable) text).setFilters(all());
    }

    public InputFilter[] getFilters() {
        return filters;
    }

    private void changed() {
        layout = null;
        requestLayout();
    }

    /** Something in the text got a mark or lost one. */
    private void marked(Object o) {
        if (o == Selection.SELECTION_END) {
            onSelectionChanged(getSelectionStart(), getSelectionEnd());
            invalidate();
            if (layout != null) bringPointIntoView(Math.max(0, getSelectionEnd()));
        } else if (!(o instanceof NoCopySpan)) {
            changed();
        }
    }

    private void tell(int step, CharSequence s, int at, int before, int after) {
        if (step == 1) onTextChanged(s, at, before, after);
        if (watchers == null || watchers.isEmpty()) return;
        for (TextWatcher w : new ArrayList<TextWatcher>(watchers)) {
            if (step == 0) w.beforeTextChanged(s, at, before, after);
            else if (step == 1) w.onTextChanged(s, at, before, after);
            else w.afterTextChanged((Editable) s);
        }
    }

    protected void onTextChanged(CharSequence s, int from, int before, int after) {}
    protected void onSelectionChanged(int from, int to) {}

    public void addTextChangedListener(TextWatcher w) {
        watchers.add(w);
    }

    public void removeTextChangedListener(TextWatcher w) {
        watchers.remove(w);
    }

    public final void setEditableFactory(Editable.Factory f) {}
    public final void setSpannableFactory(Spannable.Factory f) {}

    public CharSequence getHint() {
        return hint;
    }

    public final void setHint(CharSequence s) {
        hint = s == null ? null : TextUtils.stringOrSpannedString(s);
        if (text.length() == 0) changed();
    }

    public final void setHint(int id) {
        setHint(getResources().getText(id));
    }

    public CharSequence getError() {
        return error;
    }

    public void setError(CharSequence s) {
        Drawable d = s == null ? null : Drawables.stock("ic_dialog_alert", Theme.of(getContext()));
        if (d != null) {
            d.setBounds(0, 0, Theme.px(20), Theme.px(20));
            d.setTint(0xffd33c3c);
        }
        setError(s, d);
    }

    public void setError(CharSequence s, Drawable d) {
        error = TextUtils.isEmpty(s) ? null : s;
        beside[2] = d == null ? null : own(d);
        changed();
        showError(error != null && isFocused());
    }

    private void showError(boolean on) {
        if (errorPopup != null) errorPopup.dismiss();
        errorPopup = null;
        if (!on || !isAttachedToWindow()) return;
        TextView t = new TextView(getContext());
        t.setText(error);
        t.setPadding(Theme.px(16), Theme.px(10), Theme.px(16), Theme.px(10));
        t.setTextColor(0xffd33c3c);
        errorPopup = new PopupWindow(t, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        errorPopup.setBackgroundDrawable(Drawables.stock("opti_card", Theme.of(getContext())));
        errorPopup.showAsDropDown(this, 0, 0, Gravity.RIGHT);
    }

    // --- looks ---

    public void setTextAppearance(int style) {
        appearance(Attrs.style(getContext(), style));
        changed();
    }

    public void setTextAppearance(Context c, int style) {
        appearance(Attrs.style(c, style));
        changed();
    }

    public void setTextSize(float sp) {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
    }

    public void setTextSize(int unit, float v) {
        float px = TypedValue.applyDimension(unit, v, getResources().getDisplayMetrics());
        if (px == paint.getTextSize()) return;
        paint.setTextSize(px);
        changed();
    }

    public float getTextSize() {
        return paint.getTextSize();
    }

    public float getTextScaleX() {
        return paint.getTextScaleX();
    }

    public void setTextScaleX(float s) {
        paint.setTextScaleX(s);
        changed();
    }

    public float getLetterSpacing() {
        return paint.getLetterSpacing();
    }

    public void setLetterSpacing(float s) {
        paint.setLetterSpacing(s);
        changed();
    }

    public Locale getTextLocale() {
        return paint.getTextLocale();
    }

    public void setTextLocale(Locale l) {
        paint.setTextLocale(l);
    }

    public String getFontFeatureSettings() {
        return null;
    }

    public void setFontFeatureSettings(String s) {}
    public void setElegantTextHeight(boolean on) {}
    public void setBreakStrategy(int s) {}
    public void setHyphenationFrequency(int f) {}
    public void setMarqueeRepeatLimit(int n) {}

    public int getBreakStrategy() {
        return 0;
    }

    public int getHyphenationFrequency() {
        return 0;
    }

    public int getMarqueeRepeatLimit() {
        return 3;
    }

    public void setTextColor(int c) {
        setTextColor(ColorStateList.valueOf(c));
    }

    public void setTextColor(ColorStateList c) {
        if (c == null) throw new NullPointerException();
        colors = c;
        colored = true;
        invalidate();
    }

    public final ColorStateList getTextColors() {
        return colors != null ? colors : ColorStateList.valueOf(Theme.of(getContext()).text);
    }

    public final int getCurrentTextColor() {
        if (colors != null) {
            int c = colors.getColorForState(getDrawableState(), colors.getDefaultColor());
            if (colored || isEnabled()) return c;
        }
        int c = Theme.of(getContext()).text;
        return isEnabled() ? c : c & 0xffffff | (c >>> 24) * 2 / 5 << 24;
    }

    public final void setHintTextColor(int c) {
        setHintTextColor(ColorStateList.valueOf(c));
    }

    public final void setHintTextColor(ColorStateList c) {
        hintColors = c;
        invalidate();
    }

    public final ColorStateList getHintTextColors() {
        return hintColors;
    }

    public final int getCurrentHintTextColor() {
        return hintColors.getColorForState(getDrawableState(), hintColors.getDefaultColor());
    }

    public final void setLinkTextColor(int c) {
        setLinkTextColor(ColorStateList.valueOf(c));
    }

    public final void setLinkTextColor(ColorStateList c) {
        linkColors = c;
        paint.linkColor = c.getDefaultColor();
        invalidate();
    }

    public final ColorStateList getLinkTextColors() {
        return linkColors;
    }

    public void setHighlightColor(int c) {
        highlight = c;
        invalidate();
    }

    public int getHighlightColor() {
        return highlight;
    }

    private float shadowRadius, shadowX, shadowY;
    private int shadowColor;

    public void setShadowLayer(float r, float dx, float dy, int c) {
        paint.setShadowLayer(shadowRadius = r, shadowX = dx, shadowY = dy, shadowColor = c);
        invalidate();
    }

    public float getShadowRadius() {
        return shadowRadius;
    }

    public float getShadowDx() {
        return shadowX;
    }

    public float getShadowDy() {
        return shadowY;
    }

    public int getShadowColor() {
        return shadowColor;
    }

    public void setTypeface(Typeface t) {
        if (paint.getTypeface() == t) return;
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

    public void setPaintFlags(int f) {
        if (paint.getFlags() == f) return;
        paint.setFlags(f);
        changed();
    }

    public int getPaintFlags() {
        return paint.getFlags();
    }

    public void setGravity(int g) {
        if ((g & Gravity.HORIZONTAL_GRAVITY_MASK) == 0) g |= Gravity.LEFT;
        if ((g & Gravity.VERTICAL_GRAVITY_MASK) == 0) g |= Gravity.TOP;
        if (g == gravity) return;
        gravity = g;
        layout = null;
        invalidate();
    }

    public int getGravity() {
        return gravity;
    }

    public void setTextAlignment(int a) {
        super.setTextAlignment(a);
        layout = null;
        invalidate();
    }

    public void setAllCaps(boolean on) {
        allCaps = on;
        changed();
    }

    public void setSingleLine() {
        setSingleLine(true);
    }

    public void setSingleLine(boolean on) {
        single = on;
        if (keys != null && (type & InputType.TYPE_MASK_CLASS) == InputType.TYPE_CLASS_TEXT) type = on ? type & ~InputType.TYPE_TEXT_FLAG_MULTI_LINE : type | InputType.TYPE_TEXT_FLAG_MULTI_LINE;
        if (on && transformation == null) transformation = SingleLineTransformationMethod.getInstance();
        else if (!on && transformation instanceof SingleLineTransformationMethod) transformation = null;
        if (!on) maxLines = Integer.MAX_VALUE;
        changed();
    }

    public void setHorizontallyScrolling(boolean on) {
        scrolls = on;
        changed();
    }

    public void setMaxLines(int n) {
        maxLines = n;
        maxTall = Integer.MAX_VALUE;
        changed();
    }

    public int getMaxLines() {
        return single ? 1 : maxTall != Integer.MAX_VALUE ? -1 : maxLines;
    }

    public void setMinLines(int n) {
        minLines = n;
        minTall = -1;
        changed();
    }

    public int getMinLines() {
        return minTall >= 0 ? -1 : minLines;
    }

    public void setLines(int n) {
        setMinLines(n);
        setMaxLines(n);
    }

    public void setMinHeight(int px) {
        minTall = px;
        changed();
    }

    public int getMinHeight() {
        return minTall;
    }

    public void setMaxHeight(int px) {
        maxTall = px;
        changed();
    }

    public int getMaxHeight() {
        return maxTall == Integer.MAX_VALUE ? -1 : maxTall;
    }

    public void setHeight(int px) {
        minTall = maxTall = px;
        changed();
    }

    public void setMinWidth(int px) {
        minWide = px;
        minEms = -1;
        changed();
    }

    public int getMinWidth() {
        return minWide;
    }

    public void setMaxWidth(int px) {
        maxWide = px;
        maxEms = -1;
        changed();
    }

    public int getMaxWidth() {
        return maxWide == Integer.MAX_VALUE ? -1 : maxWide;
    }

    public void setWidth(int px) {
        minWide = maxWide = px;
        minEms = maxEms = -1;
        changed();
    }

    public void setMinEms(int n) {
        minEms = n;
        changed();
    }

    public int getMinEms() {
        return minEms;
    }

    public void setMaxEms(int n) {
        maxEms = n;
        changed();
    }

    public int getMaxEms() {
        return maxEms;
    }

    public void setEms(int n) {
        minEms = maxEms = n;
        changed();
    }

    public void setLineSpacing(float add, float by) {
        spacingAdd = add;
        spacingBy = by;
        changed();
    }

    public float getLineSpacingMultiplier() {
        return spacingBy;
    }

    public float getLineSpacingExtra() {
        return spacingAdd;
    }

    public void setEllipsize(TextUtils.TruncateAt t) {
        ellipsize = t;
        changed();
    }

    public TextUtils.TruncateAt getEllipsize() {
        return ellipsize;
    }

    public void setIncludeFontPadding(boolean on) {}

    public boolean getIncludeFontPadding() {
        return true;
    }

    public final TransformationMethod getTransformationMethod() {
        return transformation;
    }

    public final void setTransformationMethod(TransformationMethod m) {
        transformation = m;
        changed();
    }

    public final int getAutoLinkMask() {
        return autoLink;
    }

    public final void setAutoLinkMask(int m) {
        autoLink = m;
    }

    public final void setLinksClickable(boolean on) {
        linksClickable = on;
    }

    public final boolean getLinksClickable() {
        return linksClickable;
    }

    public URLSpan[] getUrls() {
        return text instanceof Spanned ? ((Spanned) text).getSpans(0, text.length(), URLSpan.class) : new URLSpan[0];
    }

    // --- pictures beside the text ---

    private Drawable own(Drawable d) {
        d.setCallback(this);
        d.setState(getDrawableState());
        if (besideTint != null) d.setTintList(besideTint);
        if (d.getBounds().isEmpty()) d.setBounds(0, 0, Math.max(0, d.getIntrinsicWidth()), Math.max(0, d.getIntrinsicHeight()));
        return d;
    }

    public void setCompoundDrawables(Drawable l, Drawable t, Drawable r, Drawable b) {
        Drawable[] now = {l, t, r, b};
        for (int i = 0; i < 4; i++) {
            if (beside[i] != null) beside[i].setCallback(null);
            beside[i] = now[i];
            if (now[i] == null) continue;
            now[i].setCallback(this);
            now[i].setState(getDrawableState());
            if (besideTint != null) now[i].setTintList(besideTint);
        }
        changed();
    }

    private Drawable picture(int id) {
        return id == 0 ? null : getContext().getDrawable(id);
    }

    public void setCompoundDrawablesWithIntrinsicBounds(int l, int t, int r, int b) {
        setCompoundDrawablesWithIntrinsicBounds(picture(l), picture(t), picture(r), picture(b));
    }

    public void setCompoundDrawablesWithIntrinsicBounds(Drawable l, Drawable t, Drawable r, Drawable b) {
        for (Drawable d : new Drawable[] {l, t, r, b}) if (d != null) d.setBounds(0, 0, Math.max(0, d.getIntrinsicWidth()), Math.max(0, d.getIntrinsicHeight()));
        setCompoundDrawables(l, t, r, b);
    }

    public void setCompoundDrawablesRelative(Drawable s, Drawable t, Drawable e, Drawable b) {
        setCompoundDrawables(s, t, e, b);
    }

    public void setCompoundDrawablesRelativeWithIntrinsicBounds(int s, int t, int e, int b) {
        setCompoundDrawablesWithIntrinsicBounds(s, t, e, b);
    }

    public void setCompoundDrawablesRelativeWithIntrinsicBounds(Drawable s, Drawable t, Drawable e, Drawable b) {
        setCompoundDrawablesWithIntrinsicBounds(s, t, e, b);
    }

    public Drawable[] getCompoundDrawables() {
        return beside.clone();
    }

    public Drawable[] getCompoundDrawablesRelative() {
        return beside.clone();
    }

    public void setCompoundDrawablePadding(int px) {
        gap = px;
        changed();
    }

    public int getCompoundDrawablePadding() {
        return gap;
    }

    public void setCompoundDrawableTintList(ColorStateList c) {
        besideTint = c;
        for (Drawable d : beside) if (d != null) d.setTintList(c);
        invalidate();
    }

    public ColorStateList getCompoundDrawableTintList() {
        return besideTint;
    }

    public void setCompoundDrawableTintMode(PorterDuff.Mode m) {
        for (Drawable d : beside) if (d != null) d.setTintMode(m);
    }

    public PorterDuff.Mode getCompoundDrawableTintMode() {
        return null;
    }

    private int wide(int i) {
        return beside[i] == null ? 0 : beside[i].getBounds().width();
    }

    private int tall(int i) {
        return beside[i] == null ? 0 : beside[i].getBounds().height();
    }

    public int getCompoundPaddingLeft() {
        return getPaddingLeft() + (beside[0] == null ? 0 : wide(0) + gap);
    }

    public int getCompoundPaddingTop() {
        return getPaddingTop() + (beside[1] == null ? 0 : tall(1) + gap);
    }

    public int getCompoundPaddingRight() {
        return getPaddingRight() + (beside[2] == null ? 0 : wide(2) + gap);
    }

    public int getCompoundPaddingBottom() {
        return getPaddingBottom() + (beside[3] == null ? 0 : tall(3) + gap);
    }

    public int getCompoundPaddingStart() {
        return getCompoundPaddingLeft();
    }

    public int getCompoundPaddingEnd() {
        return getCompoundPaddingRight();
    }

    public int getExtendedPaddingTop() {
        return getCompoundPaddingTop();
    }

    public int getExtendedPaddingBottom() {
        return getCompoundPaddingBottom();
    }

    public int getTotalPaddingLeft() {
        return getCompoundPaddingLeft();
    }

    public int getTotalPaddingRight() {
        return getCompoundPaddingRight();
    }

    public int getTotalPaddingStart() {
        return getCompoundPaddingLeft();
    }

    public int getTotalPaddingEnd() {
        return getCompoundPaddingRight();
    }

    public int getTotalPaddingTop() {
        return getExtendedPaddingTop() + down();
    }

    public int getTotalPaddingBottom() {
        return getExtendedPaddingBottom();
    }

    public void setPadding(int l, int t, int r, int b) {
        if (l != getPaddingLeft() || r != getPaddingRight()) layout = null;
        super.setPadding(l, t, r, b);
    }

    protected boolean verifyDrawable(Drawable d) {
        for (int i = 0; beside != null && i < 4; i++) if (d != null && beside[i] == d) return true;
        return super.verifyDrawable(d);
    }

    protected void drawableStateChanged() {
        super.drawableStateChanged();
        // Also called while the constructor of View runs.
        if (beside == null) return;
        for (Drawable d : beside) if (d != null && d.isStateful()) d.setState(getDrawableState());
    }

    // --- lines ---

    private boolean hinted() {
        return text.length() == 0 && hint != null && hint.length() > 0;
    }

    /** The text as it appears, for instance dots for a password. */
    private CharSequence visible() {
        if (hinted()) return hint;
        CharSequence s = text;
        if (transformation != null && !(transformation instanceof SingleLineTransformationMethod && TextUtils.indexOf(s, '\n') < 0)) s = transformation.getTransformation(s, this);
        if (!allCaps || s == null) return s == null ? "" : s;
        String upper = s.toString().toUpperCase(Locale.getDefault());
        if (!(s instanceof Spanned) || upper.length() != s.length()) return upper;
        SpannableString r = new SpannableString(upper);
        TextUtils.copySpansFrom((Spanned) s, 0, s.length(), Object.class, r, 0);
        return r;
    }

    private Layout.Alignment align() {
        int a = getTextAlignment(), g = Gravity.horizontal(gravity);
        if (a == TEXT_ALIGNMENT_CENTER) g = Gravity.CENTER_HORIZONTAL;
        else if (a == TEXT_ALIGNMENT_TEXT_END || a == TEXT_ALIGNMENT_VIEW_END) g = Gravity.RIGHT;
        else if (a == TEXT_ALIGNMENT_TEXT_START || a == TEXT_ALIGNMENT_VIEW_START) g = Gravity.LEFT;
        return g == Gravity.CENTER_HORIZONTAL ? Layout.Alignment.ALIGN_CENTER : g == Gravity.RIGHT ? Layout.Alignment.ALIGN_OPPOSITE : Layout.Alignment.ALIGN_NORMAL;
    }

    private StaticLayout make(int room) {
        boolean cut = ellipsize != null && keys == null;
        asked = room;
        StaticLayout l = StaticLayout.opti$make(visible(), paint, room, align(), spacingBy, spacingAdd, single || scrolls, cut ? maxLines : Integer.MAX_VALUE, cut ? ellipsize : null);
        layout = l;
        return l;
    }

    /** A layout for the width the view really has. */
    private Layout ready() {
        int room = Math.max(0, getWidth() - getCompoundPaddingLeft() - getCompoundPaddingRight());
        if (layout == null || !((StaticLayout) layout).opti$fit(room)) make(room);
        return layout;
    }

    public final Layout getLayout() {
        return layout;
    }

    public int getLineCount() {
        return layout == null ? 0 : layout.getLineCount();
    }

    public int getLineBounds(int i, Rect r) {
        if (layout == null) return 0;
        int base = layout.getLineBounds(i, r);
        if (r != null) r.offset(getCompoundPaddingLeft(), getTotalPaddingTop());
        return base + getTotalPaddingTop();
    }

    public int getLineHeight() {
        return Math.round(paint.getFontSpacing() * spacingBy + spacingAdd);
    }

    public int getBaseline() {
        return layout == null || layout.getLineCount() == 0 ? super.getBaseline() : getTotalPaddingTop() + layout.getLineBaseline(0);
    }

    private int bounded(int w) {
        int em = Math.round(paint.measureText("M")), pad = getCompoundPaddingLeft() + getCompoundPaddingRight();
        w = Math.min(w, maxEms >= 0 ? maxEms * em + pad : maxWide);
        return Math.max(w, minEms >= 0 ? minEms * em + pad : minWide);
    }

    protected void onMeasure(int ws, int hs) {
        int pad = getCompoundPaddingLeft() + getCompoundPaddingRight(), mode = MeasureSpec.getMode(ws), size = MeasureSpec.getSize(ws), w;
        StaticLayout l = (StaticLayout) layout;
        if (mode == MeasureSpec.EXACTLY) {
            w = size;
        } else {
            int most = mode == MeasureSpec.AT_MOST ? size : WIDE;
            int room = Math.max(0, Math.min(most, bounded(WIDE)) - pad);
            if (l == null || asked != room) l = make(room);
            w = (int) Math.ceil(l.opti$widest());
            if (text.length() > 0 && hint != null) w = Math.max(w, Math.min(room, (int) Math.ceil(Layout.getDesiredWidth(hint, paint))));
            w = Math.max(w + pad, Math.max(wide(1), wide(3)) + getPaddingLeft() + getPaddingRight());
            w = Math.max(bounded(w), getSuggestedMinimumWidth());
            if (mode == MeasureSpec.AT_MOST) w = Math.min(w, size);
        }
        int room = Math.max(0, w - pad);
        if (l == null || !l.opti$fit(room)) l = make(room);
        int h = MeasureSpec.getSize(hs);
        if (MeasureSpec.getMode(hs) != MeasureSpec.EXACTLY) {
            int n = l.getLineCount(), most = single ? 1 : Math.max(0, maxLines), high = l.getHeight();
            if (n > most) high = l.getLineTop(most);
            if (n < minLines) high += getLineHeight() * (minLines - n);
            high = Math.max(high, Math.max(tall(0), tall(2))) + getCompoundPaddingTop() + getCompoundPaddingBottom();
            high = Math.max(Math.max(Math.min(high, maxTall), minTall), Math.max(getSuggestedMinimumHeight(), opti$least()));
            h = MeasureSpec.getMode(hs) == MeasureSpec.AT_MOST ? Math.min(high, h) : high;
        }
        setMeasuredDimension(w, h);
    }

    /** How high it has to be for what a subclass draws beside the text. */
    int opti$least() {
        return 0;
    }

    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        ready();
        if (changed && keys != null && isFocused()) bringPointIntoView(Math.max(0, getSelectionEnd()));
    }

    /** How far below its place the text starts because of the gravity. */
    private int down() {
        if (layout == null) return 0;
        int room = getHeight() - getCompoundPaddingTop() - getCompoundPaddingBottom() - layout.getHeight(), g = Gravity.vertical(gravity);
        return room <= 0 || g == Gravity.TOP ? 0 : g == Gravity.BOTTOM ? room : g == Gravity.CENTER_VERTICAL ? room / 2 : 0;
    }

    protected void onDraw(Canvas c) {
        super.onDraw(c);
        Layout l = ready();
        int w = getWidth(), h = getHeight(), sx = getScrollX(), sy = getScrollY();
        int left = getCompoundPaddingLeft(), top = getCompoundPaddingTop(), right = getCompoundPaddingRight(), bottom = getCompoundPaddingBottom();
        for (int i = 0; i < 4; i++) {
            Drawable d = beside[i];
            if (d == null) continue;
            int x = i == 0 ? getPaddingLeft() : i == 2 ? w - getPaddingRight() - wide(2) : left + (w - left - right - wide(i)) / 2;
            int y = i == 1 ? getPaddingTop() : i == 3 ? h - getPaddingBottom() - tall(3) : top + (h - top - bottom - tall(i)) / 2;
            c.save();
            c.translate(sx + x, sy + y);
            d.draw(c);
            c.restore();
        }
        c.save();
        // The text may be longer than its place, but it does not leave the padding.
        c.clipRect(sx + left, sy + (sy == 0 ? 0 : top), sx + w - right, sy + h - (l.getHeight() > h - top - bottom ? bottom : 0));
        c.translate(left, top + down());
        paint.drawableState = getDrawableState();
        int from = getSelectionStart(), to = getSelectionEnd();
        if (from >= 0 && from != to && (isFocused() || selectable)) {
            Path p = new Path();
            l.getSelectionPath(Math.min(from, to), Math.max(from, to), p);
            Paint q = new Paint();
            q.setColor(highlight);
            c.drawPath(p, q);
        }
        paint.setColor(hinted() ? getCurrentHintTextColor() : getCurrentTextColor());
        paint.setStyle(Paint.Style.FILL);
        l.draw(c);
        if (keys != null && cursorVisible && isFocused() && isEnabled() && to >= 0 && from == to) {
            int at = hinted() ? 0 : to, line = l.getLineForOffset(at);
            float x = Math.max(Theme.dp(1), Math.min(l.getPrimaryHorizontal(at), Math.max(l.getWidth(), l.getLineRight(line)) - Theme.dp(1)));
            Paint q = new Paint();
            q.setColor(Theme.of(getContext()).accent);
            c.drawRect(x - Theme.dp(1), l.getLineTop(line), x + Theme.dp(1), l.getLineTop(line) - l.getLineAscent(line) + paint.descent(), q);
        }
        c.restore();
    }

    public void getFocusedRect(Rect r) {
        int at = getSelectionEnd();
        if (layout == null || at < 0) {
            super.getFocusedRect(r);
            return;
        }
        int line = layout.getLineForOffset(at), x = (int) layout.getPrimaryHorizontal(at);
        r.set(x - 1, layout.getLineTop(line), x + 1, layout.getLineBottom(line));
        r.offset(getCompoundPaddingLeft(), getTotalPaddingTop());
    }

    /** Scrolls so far that a place in the text can be seen. */
    public boolean bringPointIntoView(int at) {
        if (getWidth() == 0) return false;
        Layout l = ready();
        int line = l.getLineForOffset(Math.min(at, text.length()));
        int w = l.getWidth(), h = getHeight() - getCompoundPaddingTop() - getCompoundPaddingBottom(), sx = getScrollX(), sy = getScrollY();
        int x = (int) l.getPrimaryHorizontal(at), top = l.getLineTop(line), bottom = l.getLineBottom(line);
        int nx = sx, ny = sy;
        if (l.getLineWidth(line) <= w && !(single || scrolls)) nx = 0;
        else if (x < sx) nx = x;
        else if (x > sx + w) nx = x - w;
        else if (l.getLineWidth(line) <= w) nx = 0;
        if (l.getHeight() <= h) ny = 0;
        else if (top < sy) ny = top;
        else if (bottom > sy + h) ny = bottom - h;
        if (nx == sx && ny == sy) return false;
        scrollTo(nx, ny);
        return true;
    }

    protected int computeVerticalScrollRange() {
        return layout == null ? super.computeVerticalScrollRange() : layout.getHeight();
    }

    protected int computeVerticalScrollExtent() {
        return getHeight() - getCompoundPaddingTop() - getCompoundPaddingBottom();
    }

    protected int computeHorizontalScrollRange() {
        return layout == null || layout.getLineCount() == 0 ? super.computeHorizontalScrollRange() : (int) Math.max(layout.getWidth(), layout.getLineRight(0));
    }

    protected int computeHorizontalScrollExtent() {
        return getWidth() - getCompoundPaddingLeft() - getCompoundPaddingRight();
    }

    public void setScroller(Scroller s) {}
    public void debug(int depth) {}

    public boolean onPreDraw() {
        return true;
    }

    public boolean moveCursorToVisibleOffset() {
        return false;
    }

    protected boolean isPaddingOffsetRequired() {
        return false;
    }

    // --- typing ---

    private static boolean multi(int t) {
        return (t & InputType.TYPE_MASK_CLASS) == InputType.TYPE_CLASS_TEXT && (t & InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0;
    }

    private static boolean secret(int t) {
        int c = t & InputType.TYPE_MASK_CLASS, v = t & InputType.TYPE_MASK_VARIATION;
        return c == InputType.TYPE_CLASS_TEXT && (v == InputType.TYPE_TEXT_VARIATION_PASSWORD || v == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD) || c == InputType.TYPE_CLASS_NUMBER && v == InputType.TYPE_NUMBER_VARIATION_PASSWORD;
    }

    private void setType(int t) {
        type = t;
        switch (t & InputType.TYPE_MASK_CLASS) {
            case InputType.TYPE_CLASS_NUMBER:
                keys = DigitsKeyListener.getInstance((t & InputType.TYPE_NUMBER_FLAG_SIGNED) != 0, (t & InputType.TYPE_NUMBER_FLAG_DECIMAL) != 0);
                break;
            case InputType.TYPE_CLASS_PHONE:
                keys = DialerKeyListener.getInstance();
                break;
            case InputType.TYPE_CLASS_DATETIME:
                keys = DateTimeKeyListener.getInstance();
                break;
            case InputType.TYPE_CLASS_TEXT:
                keys = TextKeyListener.getInstance();
                break;
            default:
                keys = null;
        }
        if (secret(t)) transformation = PasswordTransformationMethod.getInstance();
        else if (transformation instanceof PasswordTransformationMethod) transformation = null;
    }

    public void setInputType(int t) {
        boolean before = keys != null;
        setType(t);
        // An odd rule, but Android's: a password in one line keeps being in one line.
        single = !multi(t) && t != 0;
        if (single && transformation == null) transformation = SingleLineTransformationMethod.getInstance();
        retype(before);
    }

    public void setRawInputType(int t) {
        type = t;
    }

    public int getInputType() {
        return type;
    }

    public final KeyListener getKeyListener() {
        return keys;
    }

    public void setKeyListener(KeyListener k) {
        boolean before = keys != null;
        keys = k;
        type = k == null ? 0 : k.getInputType();
        if (k != null && !single && (type & InputType.TYPE_MASK_CLASS) == InputType.TYPE_CLASS_TEXT) type |= InputType.TYPE_TEXT_FLAG_MULTI_LINE;
        retype(before);
    }

    private void retype(boolean before) {
        boolean now = keys != null;
        if (now != before) {
            setFocusable(now);
            setFocusableInTouchMode(now);
            setClickable(now);
            setLongClickable(now);
        }
        if (now && movement == null) movement = ArrowKeyMovementMethod.getInstance();
        if (now && !(text instanceof Editable)) setText(text, BufferType.EDITABLE);
        else if (text instanceof Editable) ((Editable) text).setFilters(all());
        changed();
    }

    public final MovementMethod getMovementMethod() {
        return movement;
    }

    public final void setMovementMethod(MovementMethod m) {
        if (movement == m) return;
        movement = m;
        if (m == null) return;
        if (!(text instanceof Spannable)) setText(text, BufferType.SPANNABLE);
        setFocusable(true);
        setClickable(true);
        setLongClickable(true);
    }

    public void setImeOptions(int o) {
        options = o;
    }

    public int getImeOptions() {
        return options;
    }

    public void setImeActionLabel(CharSequence s, int id) {
        actionLabel = s;
        actionId = id;
    }

    public CharSequence getImeActionLabel() {
        return actionLabel;
    }

    public int getImeActionId() {
        return actionId;
    }

    public void setPrivateImeOptions(String s) {
        privateOptions = s;
    }

    public String getPrivateImeOptions() {
        return privateOptions;
    }

    private Bundle extras;

    public void setInputExtras(int id) {}

    public Bundle getInputExtras(boolean create) {
        if (extras == null && create) extras = new Bundle();
        return extras;
    }

    public final void setShowSoftInputOnFocus(boolean on) {
        noKeyboard = !on;
    }

    public final boolean getShowSoftInputOnFocus() {
        return !noKeyboard;
    }

    private boolean noKeyboard;

    public void setOnEditorActionListener(OnEditorActionListener l) {
        onAction = l;
    }

    /** What the enter key of the keyboard means here. */
    public void onEditorAction(int action) {
        if (onAction != null && onAction.onEditorAction(this, action, null)) return;
        if (action == EditorInfo.IME_ACTION_NEXT || action == EditorInfo.IME_ACTION_PREVIOUS) {
            View v = focusSearch(action == EditorInfo.IME_ACTION_NEXT ? FOCUS_FORWARD : FOCUS_BACKWARD);
            if (v != null) v.requestFocus();
        } else {
            Host.keyboard(false);
        }
    }

    public boolean onCheckIsTextEditor() {
        return keys != null && type != 0 || keys != null && getDefaultEditable();
    }

    public InputConnection onCreateInputConnection(EditorInfo i) {
        if (!onCheckIsTextEditor() || !isEnabled()) return null;
        i.inputType = type;
        i.imeOptions = options;
        i.actionId = actionId;
        i.actionLabel = actionLabel;
        i.hintText = hint;
        i.initialSelStart = getSelectionStart();
        i.initialSelEnd = getSelectionEnd();
        return new android.view.inputmethod.BaseInputConnection(this, true);
    }

    public boolean isInputMethodTarget() {
        return isFocused() && onCheckIsTextEditor();
    }

    public void beginBatchEdit() {}
    public void endBatchEdit() {}
    public void onBeginBatchEdit() {}
    public void onEndBatchEdit() {}
    public void clearComposingText() {}
    public void onCommitCompletion(android.view.inputmethod.CompletionInfo i) {}
    public void onCommitCorrection(android.view.inputmethod.CorrectionInfo i) {}

    public boolean onPrivateIMECommand(String action, Bundle b) {
        return false;
    }

    private int from() {
        return Math.max(0, Math.min(getSelectionStart(), getSelectionEnd()));
    }

    private int to() {
        return Math.max(0, Math.max(getSelectionStart(), getSelectionEnd()));
    }

    public boolean opti$typed(String s) {
        if (keys == null || !isEnabled()) return false;
        endMode();
        ((Editable) text).replace(from(), to(), s);
        return true;
    }

    /** Puts the cursor somewhere, or with shift the end of the selection. */
    private boolean cursor(int at, boolean select) {
        Spannable s = (Spannable) text;
        at = Math.max(0, Math.min(at, s.length()));
        if (select) Selection.extendSelection(s, at);
        else Selection.setSelection(s, at);
        return true;
    }

    public boolean onKeyDown(int code, KeyEvent e) {
        if (!isEnabled()) return super.onKeyDown(code, e);
        if (text instanceof Editable && keys != null && edit(code, e)) return true;
        if (movement != null && text instanceof Spannable && layout != null && movement.onKeyDown(this, (Spannable) text, code, e)) return true;
        return keys == null && super.onKeyDown(code, e);
    }

    private boolean edit(int code, KeyEvent e) {
        Editable s = (Editable) text;
        int a = from(), b = to(), end = getSelectionEnd();
        boolean shift = e.isShiftPressed();
        if (keys.onKeyDown(this, s, code, e)) return true;
        switch (code) {
            case KeyEvent.KEYCODE_ENTER:
                int action = options & EditorInfo.IME_MASK_ACTION;
                if (!single && multi(type) && (action == EditorInfo.IME_ACTION_UNSPECIFIED || (options & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0)) return opti$typed("\n");
                if (!single && !multi(type) && action == 0 && onAction == null) return opti$typed("\n");
                if (actionId != 0) action = actionId;
                View next = focusSearch(FOCUS_FORWARD);
                if (action == EditorInfo.IME_ACTION_UNSPECIFIED) action = next != null && next.onCheckIsTextEditor() ? EditorInfo.IME_ACTION_NEXT : EditorInfo.IME_ACTION_DONE;
                onEditorAction(action);
                return true;
            case KeyEvent.KEYCODE_DEL:
                if (a == b && a > 0) a -= a > 1 && Character.isLowSurrogate(s.charAt(a - 1)) ? 2 : 1;
                endMode();
                s.delete(a, b);
                return true;
            case KeyEvent.KEYCODE_FORWARD_DEL:
                if (a == b && b < s.length()) b += Character.isHighSurrogate(s.charAt(b)) && b + 1 < s.length() ? 2 : 1;
                s.delete(a, b);
                return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                return cursor(a != b && !shift ? a : end - 1, shift);
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                return cursor(a != b && !shift ? b : end + 1, shift);
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
                Layout l = ready();
                int line = l.getLineForOffset(end) + (code == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1);
                // From the first and the last line the focus moves on.
                return line >= 0 && line < l.getLineCount() && cursor(l.getOffsetForHorizontal(line, l.getPrimaryHorizontal(end)), shift);
            case KeyEvent.KEYCODE_MOVE_HOME:
                return cursor(layout == null ? 0 : layout.getLineStart(layout.getLineForOffset(end)), shift);
            case KeyEvent.KEYCODE_MOVE_END:
                return cursor(layout == null ? s.length() : layout.getLineVisibleEnd(layout.getLineForOffset(end)), shift);
        }
        return false;
    }

    public boolean onKeyUp(int code, KeyEvent e) {
        if (movement != null && text instanceof Spannable && movement.onKeyUp(this, (Spannable) text, code, e)) return true;
        return keys == null ? super.onKeyUp(code, e) : code == KeyEvent.KEYCODE_ENTER;
    }

    protected void onFocusChanged(boolean on, int direction, Rect before) {
        super.onFocusChanged(on, direction, before);
        if (on && selectOnFocus && text instanceof Spannable) Selection.selectAll((Spannable) text);
        if (on && keys != null && getSelectionEnd() < 0) Selection.setSelection((Spannable) text, text.length());
        if (!on) endMode();
        if (error != null) showError(on);
        if (transformation != null) transformation.onFocusChanged(this, text, on, direction, before);
        invalidate();
    }

    // --- selecting ---

    public int getSelectionStart() {
        return Selection.getSelectionStart(text);
    }

    public int getSelectionEnd() {
        return Selection.getSelectionEnd(text);
    }

    public boolean hasSelection() {
        int a = getSelectionStart(), b = getSelectionEnd();
        return a >= 0 && a != b;
    }

    public void setTextIsSelectable(boolean on) {
        if (on == selectable) return;
        selectable = on;
        setFocusableInTouchMode(on);
        setFocusable(on);
        setClickable(on);
        setLongClickable(on);
        movement = on ? ArrowKeyMovementMethod.getInstance() : null;
        setText(text, on ? BufferType.SPANNABLE : BufferType.NORMAL);
    }

    public boolean isTextSelectable() {
        return selectable;
    }

    public void setSelectAllOnFocus(boolean on) {
        selectOnFocus = on;
        if (on && !(text instanceof Spannable)) setText(text, BufferType.SPANNABLE);
    }

    public void setCursorVisible(boolean on) {
        cursorVisible = on;
        invalidate();
    }

    public boolean isCursorVisible() {
        return cursorVisible;
    }

    public void setCustomSelectionActionModeCallback(ActionMode.Callback c) {
        selectionCallback = c;
    }

    public ActionMode.Callback getCustomSelectionActionModeCallback() {
        return selectionCallback;
    }

    public void setCustomInsertionActionModeCallback(ActionMode.Callback c) {
        insertionCallback = c;
    }

    public ActionMode.Callback getCustomInsertionActionModeCallback() {
        return insertionCallback;
    }

    public boolean isSuggestionsEnabled() {
        return false;
    }

    public boolean didTouchFocusSelect() {
        return false;
    }

    private void endMode() {
        ActionMode m = mode;
        mode = null;
        if (m != null) m.finish();
    }

    private ClipboardManager clips() {
        return (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
    }

    /** Offers what can be done with the selection, or at the cursor. */
    private void startMode() {
        if (mode != null) return;
        final ActionMode.Callback own = hasSelection() ? selectionCallback : insertionCallback;
        mode = startActionMode(new ActionMode.Callback() {
            private void add(Menu m, int id, int title) {
                m.add(0, id, 0, title).setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS | MenuItem.SHOW_AS_ACTION_WITH_TEXT);
            }

            public boolean onCreateActionMode(ActionMode a, Menu m) {
                boolean some = hasSelection() && !(transformation instanceof PasswordTransformationMethod);
                if (some && keys != null) add(m, android.R.id.cut, android.R.string.cut);
                if (some) add(m, android.R.id.copy, android.R.string.copy);
                if (keys != null && clips().hasPrimaryClip()) add(m, android.R.id.paste, android.R.string.paste);
                if (text.length() > 0 && to() - from() < text.length()) add(m, android.R.id.selectAll, android.R.string.selectAll);
                return (own == null || own.onCreateActionMode(a, m)) && m.size() > 0;
            }

            public boolean onPrepareActionMode(ActionMode a, Menu m) {
                return own != null && own.onPrepareActionMode(a, m);
            }

            public boolean onActionItemClicked(ActionMode a, MenuItem i) {
                return own != null && own.onActionItemClicked(a, i) || onTextContextMenuItem(i.getItemId());
            }

            public void onDestroyActionMode(ActionMode a) {
                if (own != null) own.onDestroyActionMode(a);
                mode = null;
                if (hasSelection()) Selection.setSelection((Spannable) text, to());
            }
        });
    }

    public boolean onTextContextMenuItem(int id) {
        int a = from(), b = to();
        if (id == android.R.id.selectAll) {
            Selection.selectAll((Spannable) text);
            if (mode != null) mode.invalidate();
        } else if (id == android.R.id.cut || id == android.R.id.copy) {
            clips().setPrimaryClip(ClipData.newPlainText(null, text.subSequence(a, b)));
            if (id == android.R.id.cut) ((Editable) text).delete(a, b);
            endMode();
        } else if (id == android.R.id.paste || id == android.R.id.pasteAsPlainText) {
            ClipData c = clips().getPrimaryClip();
            endMode();
            if (c != null && c.getItemCount() > 0) ((Editable) text).replace(a, b, c.getItemAt(0).coerceToText(getContext()).toString());
        } else {
            return false;
        }
        return true;
    }

    public int getOffsetForPosition(float x, float y) {
        if (layout == null) return -1;
        if (hinted()) return 0;
        Layout l = ready();
        int line = l.getLineForVertical((int) (y - getTotalPaddingTop() + getScrollY()));
        return l.getLineCount() == 0 ? 0 : l.getOffsetForHorizontal(line, x - getTotalPaddingLeft() + getScrollX());
    }

    public boolean performLongClick() {
        if (super.performLongClick()) return true;
        if (keys == null && !selectable || !(text instanceof Spannable)) return false;
        int at = Math.max(0, getOffsetForPosition(lastX, lastY)), a = at, b = at;
        while (a > 0 && Character.isLetterOrDigit(text.charAt(a - 1))) a--;
        while (b < text.length() && Character.isLetterOrDigit(text.charAt(b))) b++;
        requestFocus();
        endMode();
        Selection.setSelection((Spannable) text, a, b);
        selecting = true;
        startMode();
        return true;
    }

    /** Whether a finger moves the text itself. */
    private boolean movable() {
        return layout != null && (keys != null || movement instanceof android.text.method.ScrollingMovementMethod)
            && (canScrollVertically(1) || canScrollVertically(-1) || (single || scrolls) && (canScrollHorizontally(1) || canScrollHorizontally(-1)));
    }

    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        switch (e.getAction()) {
            case MotionEvent.ACTION_DOWN:
                downX = lastX = x;
                downY = lastY = y;
                dragging = selecting = false;
                if (movable() && getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                break;
            case MotionEvent.ACTION_MOVE:
                if (selecting) {
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    Selection.extendSelection((Spannable) text, Math.max(0, getOffsetForPosition(x, y)));
                    return true;
                }
                int slop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
                if (!dragging && movable() && Math.max(Math.abs(x - downX), Math.abs(y - downY)) > slop) {
                    dragging = true;
                    cancelLongPress();
                    setPressed(false);
                }
                if (dragging) {
                    int mx = Math.max(0, computeHorizontalScrollRange() - computeHorizontalScrollExtent()), my = Math.max(0, computeVerticalScrollRange() - computeVerticalScrollExtent());
                    scrollTo(single || scrolls ? Math.max(0, Math.min(mx, getScrollX() + (int) (lastX - x))) : getScrollX(), Math.max(0, Math.min(my, getScrollY() + (int) (lastY - y))));
                    lastX = x;
                    lastY = y;
                    return true;
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (!dragging && !selecting) break;
                dragging = selecting = false;
                setPressed(false);
                cancelLongPress();
                return true;
        }
        // The press that takes the focus also puts the cursor.
        boolean tap = e.getAction() == MotionEvent.ACTION_UP && isEnabled() && x >= 0 && y >= 0 && x < getWidth() && y < getHeight();
        boolean r = super.onTouchEvent(e);
        if (!isEnabled() || !(text instanceof Spannable) || layout == null) return r;
        if (movement != null) r |= movement.onTouchEvent(this, (Spannable) text, e);
        if (tap && (keys != null || selectable)) {
            requestFocus();
            boolean same = keys != null && !hasSelection() && getOffsetForPosition(x, y) == getSelectionEnd() && Host.keyboardShown();
            endMode();
            if (!selectOnFocus || !hasSelection()) Selection.setSelection((Spannable) text, Math.max(0, getOffsetForPosition(x, y)));
            if (keys != null && !noKeyboard) Host.keyboard(true);
            // A second tap at the cursor is for pasting.
            if (same && clips().hasPrimaryClip()) startMode();
            r = true;
        }
        return r;
    }

    // --- keeping ---

    public void setFreezesText(boolean on) {
        freezes = on;
    }

    public boolean getFreezesText() {
        return freezes;
    }

    public Parcelable onSaveInstanceState() {
        Parcelable above = super.onSaveInstanceState();
        if (!freezes && keys == null) return above;
        SavedState s = new SavedState(above);
        s.text = text instanceof Editable ? new SpannableString(text) : text;
        s.from = getSelectionStart();
        s.to = getSelectionEnd();
        return s;
    }

    public void onRestoreInstanceState(Parcelable p) {
        if (!(p instanceof SavedState)) {
            super.onRestoreInstanceState(p);
            return;
        }
        SavedState s = (SavedState) p;
        super.onRestoreInstanceState(s.getSuperState());
        setText(s.text);
        if (s.from >= 0 && s.to >= 0 && text instanceof Spannable) Selection.setSelection((Spannable) text, Math.min(s.from, text.length()), Math.min(s.to, text.length()));
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.TextView";
    }

    public void findViewsWithText(ArrayList<View> out, CharSequence s, int flags) {
        if (text.toString().toLowerCase().contains(s.toString().toLowerCase())) out.add(this);
    }

    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        endMode();
        showError(false);
    }
}

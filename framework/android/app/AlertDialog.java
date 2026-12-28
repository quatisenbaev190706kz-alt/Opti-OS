package android.app;

import android.content.Context;
import android.content.DialogInterface;
import android.database.Cursor;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Message;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CursorAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;
import opti.Theme;

public class AlertDialog extends Dialog implements DialogInterface {
    @Deprecated
    public static final int THEME_TRADITIONAL = 1, THEME_HOLO_DARK = 2, THEME_HOLO_LIGHT = 3, THEME_DEVICE_DEFAULT_DARK = 4, THEME_DEVICE_DEFAULT_LIGHT = 5;

    private CharSequence title, message;
    private Drawable icon;
    private View customTitle, custom;
    private int customLayout;
    private int[] room;
    private final CharSequence[] labels = new CharSequence[3];
    private final OnClickListener[] clicks = new OnClickListener[3];
    private final Message[] messages = new Message[3];
    private final Button[] buttons = new Button[3];
    private ListView list;
    private boolean built;
    private TextView titleView, messageView;
    private ImageView iconView;
    private View top;

    protected AlertDialog(Context c) {
        this(c, 0);
    }

    protected AlertDialog(Context c, boolean cancelable, OnCancelListener l) {
        this(c, 0);
        setCancelable(cancelable);
        setOnCancelListener(l);
    }

    protected AlertDialog(Context c, int theme) {
        super(c, theme(theme), android.R.attr.alertDialogTheme);
        getWindow().requestFeature(Window.FEATURE_NO_TITLE);
    }

    /** The first ones have small numbers instead of a style. */
    private static int theme(int t) {
        switch (t) {
            case THEME_TRADITIONAL:
            case THEME_HOLO_DARK:
            case THEME_DEVICE_DEFAULT_DARK: return android.R.style.Theme_DeviceDefault_Dialog;
            case THEME_HOLO_LIGHT:
            case THEME_DEVICE_DEFAULT_LIGHT: return android.R.style.Theme_DeviceDefault_Light_Dialog;
            default: return t;
        }
    }

    private static LinearLayout.LayoutParams wide() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        built = true;
        Context c = getContext();
        Theme t = Theme.of(c);
        LinearLayout all = new LinearLayout(c);
        all.setOrientation(LinearLayout.VERTICAL);
        int side = Theme.px(24);

        if (customTitle != null) {
            all.addView(customTitle, wide());
        } else {
            LinearLayout row = new LinearLayout(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(side, Theme.px(20), side, Theme.px(8));
            iconView = new ImageView(c);
            iconView.setId(android.R.id.icon);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Theme.px(28), Theme.px(28));
            p.rightMargin = Theme.px(12);
            row.addView(iconView, p);
            titleView = new TextView(c);
            titleView.setTextSize(20);
            titleView.setTextColor(t.text);
            titleView.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            titleView.setMaxLines(2);
            titleView.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(titleView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            all.addView(top = row, wide());
        }

        // The message and the list give way when there is little room.
        if (message != null || list == null && custom == null && customLayout == 0) {
            ScrollView s = new ScrollView(c);
            messageView = new TextView(c);
            messageView.setId(android.R.id.message);
            messageView.setTextSize(16);
            messageView.setTextColor(t.faint);
            messageView.setPadding(side, Theme.px(title == null && customTitle == null ? 20 : 4), side, Theme.px(8));
            s.addView(messageView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            LinearLayout.LayoutParams p = wide();
            p.weight = 1;
            all.addView(s, p);
        }
        if (list != null) {
            LinearLayout.LayoutParams p = wide();
            p.weight = 1;
            all.addView(list, p);
        }
        if (custom != null || customLayout != 0) {
            FrameLayout box = new FrameLayout(c);
            box.setId(android.R.id.custom);
            if (custom == null) custom = LayoutInflater.from(c).inflate(customLayout, box, false);
            if (room != null) box.setPadding(room[0], room[1], room[2], room[3]);
            box.addView(custom, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            LinearLayout.LayoutParams p = wide();
            p.weight = list == null ? 1 : 0;
            all.addView(box, p);
        }

        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.RIGHT);
        row.setPadding(Theme.px(12), Theme.px(4), Theme.px(12), Theme.px(8));
        // From left to right: neutral, negative, positive.
        int[] ids = {android.R.id.button1, android.R.id.button2, android.R.id.button3};
        for (int i = 2; i >= 0; i--) {
            final int at = i;
            Button b = buttons[i] = new Button(c);
            b.setId(ids[i]);
            b.setBackground(opti.Drawables.stock("opti_press", t));
            b.setTextColor(t.accent);
            b.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            b.setMinWidth(Theme.px(48));
            b.setPadding(Theme.px(14), 0, Theme.px(14), 0);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (clicks[at] != null) clicks[at].onClick(AlertDialog.this, -1 - at);
                    if (messages[at] != null) Message.obtain(messages[at]).sendToTarget();
                    dismiss();
                }
            });
            row.addView(b);
        }
        all.addView(row, wide());
        refresh();
        setContentView(all, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void refresh() {
        if (!built) return;
        if (titleView != null) {
            titleView.setText(title);
            iconView.setImageDrawable(icon);
            iconView.setVisibility(icon == null ? View.GONE : View.VISIBLE);
            top.setVisibility(TextUtils.isEmpty(title) ? View.GONE : View.VISIBLE);
        }
        if (messageView != null) {
            messageView.setText(message);
            ((View) messageView.getParent()).setVisibility(TextUtils.isEmpty(message) ? View.GONE : View.VISIBLE);
        }
        boolean any = false;
        for (int i = 0; i < 3; i++) {
            boolean on = !TextUtils.isEmpty(labels[i]);
            buttons[i].setText(labels[i]);
            buttons[i].setVisibility(on ? View.VISIBLE : View.GONE);
            any |= on;
        }
        ((View) buttons[0].getParent()).setVisibility(any ? View.VISIBLE : View.GONE);
    }

    /** Null until the dialog has been shown, as in Android. */
    public Button getButton(int which) {
        return which >= BUTTON_NEUTRAL && which <= BUTTON_POSITIVE ? buttons[-1 - which] : null;
    }

    public ListView getListView() {
        return list;
    }

    public void setTitle(CharSequence s) {
        super.setTitle(s);
        title = s;
        refresh();
    }

    public void setCustomTitle(View v) {
        customTitle = v;
    }

    public void setMessage(CharSequence s) {
        message = s;
        refresh();
    }

    public void setView(View v) {
        custom = v;
        customLayout = 0;
        room = null;
    }

    public void setView(View v, int left, int top, int right, int bottom) {
        setView(v);
        room = new int[] {left, top, right, bottom};
    }

    public void setButton(int which, CharSequence s, Message m) {
        labels[-1 - which] = s;
        clicks[-1 - which] = null;
        messages[-1 - which] = m;
        refresh();
    }

    public void setButton(int which, CharSequence s, OnClickListener l) {
        labels[-1 - which] = s;
        clicks[-1 - which] = l;
        messages[-1 - which] = null;
        refresh();
    }

    @Deprecated
    public void setButton(CharSequence s, OnClickListener l) {
        setButton(BUTTON_POSITIVE, s, l);
    }

    @Deprecated
    public void setButton(CharSequence s, Message m) {
        setButton(BUTTON_POSITIVE, s, m);
    }

    @Deprecated
    public void setButton2(CharSequence s, OnClickListener l) {
        setButton(BUTTON_NEGATIVE, s, l);
    }

    @Deprecated
    public void setButton2(CharSequence s, Message m) {
        setButton(BUTTON_NEGATIVE, s, m);
    }

    @Deprecated
    public void setButton3(CharSequence s, OnClickListener l) {
        setButton(BUTTON_NEUTRAL, s, l);
    }

    @Deprecated
    public void setButton3(CharSequence s, Message m) {
        setButton(BUTTON_NEUTRAL, s, m);
    }

    public void setIcon(int id) {
        setIcon(id == 0 ? null : getContext().getDrawable(id));
    }

    public void setIcon(Drawable d) {
        icon = d;
        refresh();
    }

    public void setIconAttribute(int attr) {
        TypedValue v = new TypedValue();
        if (getContext().getTheme().resolveAttribute(attr, v, true)) setIcon(v.resourceId);
    }

    public void setInverseBackgroundForced(boolean on) {}

    public boolean onKeyDown(int code, KeyEvent e) {
        return super.onKeyDown(code, e);
    }

    public boolean onKeyUp(int code, KeyEvent e) {
        return super.onKeyUp(code, e);
    }

    public static class Builder {
        private final Context context;
        private final int theme;
        private CharSequence title, message;
        private Drawable icon;
        private View customTitle, view;
        private int layout, choice, checked = -1;
        private int[] room;
        private final CharSequence[] labels = new CharSequence[3];
        private final OnClickListener[] clicks = new OnClickListener[3];
        private boolean cancelable = true;
        private OnCancelListener onCancel;
        private OnDismissListener onDismiss;
        private OnKeyListener onKey;
        private AdapterView.OnItemSelectedListener onSelect;
        private CharSequence[] items;
        private boolean[] marks;
        private Cursor cursor;
        private String label, mark;
        private ListAdapter adapter;
        private OnClickListener onPick;
        private OnMultiChoiceClickListener onMark;

        public Builder(Context c) {
            this(c, 0);
        }

        public Builder(Context c, int theme) {
            int t = theme(theme);
            context = new android.view.ContextThemeWrapper(c, t != 0 ? t : opti.Themes.dialog(c, android.R.attr.alertDialogTheme));
            this.theme = theme;
            base = c;
        }

        private final Context base;

        public Context getContext() {
            return context;
        }

        public Builder setTitle(int id) {
            return setTitle(context.getText(id));
        }

        public Builder setTitle(CharSequence s) {
            title = s;
            return this;
        }

        public Builder setCustomTitle(View v) {
            customTitle = v;
            return this;
        }

        public Builder setMessage(int id) {
            return setMessage(context.getText(id));
        }

        public Builder setMessage(CharSequence s) {
            message = s;
            return this;
        }

        public Builder setIcon(int id) {
            return setIcon(id == 0 ? null : context.getDrawable(id));
        }

        public Builder setIcon(Drawable d) {
            icon = d;
            return this;
        }

        public Builder setIconAttribute(int attr) {
            TypedValue v = new TypedValue();
            return context.getTheme().resolveAttribute(attr, v, true) ? setIcon(v.resourceId) : this;
        }

        private Builder button(int i, CharSequence s, OnClickListener l) {
            labels[i] = s;
            clicks[i] = l;
            return this;
        }

        public Builder setPositiveButton(int id, OnClickListener l) {
            return button(0, context.getText(id), l);
        }

        public Builder setPositiveButton(CharSequence s, OnClickListener l) {
            return button(0, s, l);
        }

        public Builder setNegativeButton(int id, OnClickListener l) {
            return button(1, context.getText(id), l);
        }

        public Builder setNegativeButton(CharSequence s, OnClickListener l) {
            return button(1, s, l);
        }

        public Builder setNeutralButton(int id, OnClickListener l) {
            return button(2, context.getText(id), l);
        }

        public Builder setNeutralButton(CharSequence s, OnClickListener l) {
            return button(2, s, l);
        }

        public Builder setCancelable(boolean on) {
            cancelable = on;
            return this;
        }

        public Builder setOnCancelListener(OnCancelListener l) {
            onCancel = l;
            return this;
        }

        public Builder setOnDismissListener(OnDismissListener l) {
            onDismiss = l;
            return this;
        }

        public Builder setOnKeyListener(OnKeyListener l) {
            onKey = l;
            return this;
        }

        public Builder setOnItemSelectedListener(AdapterView.OnItemSelectedListener l) {
            onSelect = l;
            return this;
        }

        public Builder setItems(int id, OnClickListener l) {
            return setItems(context.getResources().getTextArray(id), l);
        }

        public Builder setItems(CharSequence[] s, OnClickListener l) {
            items = s;
            onPick = l;
            return this;
        }

        public Builder setAdapter(ListAdapter a, OnClickListener l) {
            adapter = a;
            onPick = l;
            return this;
        }

        public Builder setCursor(Cursor c, OnClickListener l, String column) {
            cursor = c;
            label = column;
            onPick = l;
            return this;
        }

        public Builder setMultiChoiceItems(int id, boolean[] on, OnMultiChoiceClickListener l) {
            return setMultiChoiceItems(context.getResources().getTextArray(id), on, l);
        }

        public Builder setMultiChoiceItems(CharSequence[] s, boolean[] on, OnMultiChoiceClickListener l) {
            items = s;
            marks = on;
            onMark = l;
            choice = ListView.CHOICE_MODE_MULTIPLE;
            return this;
        }

        public Builder setMultiChoiceItems(Cursor c, String checked, String column, OnMultiChoiceClickListener l) {
            cursor = c;
            mark = checked;
            label = column;
            onMark = l;
            choice = ListView.CHOICE_MODE_MULTIPLE;
            return this;
        }

        public Builder setSingleChoiceItems(int id, int at, OnClickListener l) {
            return setSingleChoiceItems(context.getResources().getTextArray(id), at, l);
        }

        public Builder setSingleChoiceItems(CharSequence[] s, int at, OnClickListener l) {
            items = s;
            return single(at, l);
        }

        public Builder setSingleChoiceItems(ListAdapter a, int at, OnClickListener l) {
            adapter = a;
            return single(at, l);
        }

        public Builder setSingleChoiceItems(Cursor c, int at, String column, OnClickListener l) {
            cursor = c;
            label = column;
            return single(at, l);
        }

        private Builder single(int at, OnClickListener l) {
            checked = at;
            onPick = l;
            choice = ListView.CHOICE_MODE_SINGLE;
            return this;
        }

        public Builder setView(int id) {
            view = null;
            layout = id;
            return this;
        }

        public Builder setView(View v) {
            view = v;
            layout = 0;
            return this;
        }

        public Builder setView(View v, int left, int top, int right, int bottom) {
            room = new int[] {left, top, right, bottom};
            return setView(v);
        }

        public Builder setInverseBackgroundForced(boolean on) {
            return this;
        }

        public Builder setRecycleOnMeasureEnabled(boolean on) {
            return this;
        }

        private ListView list(final AlertDialog d) {
            int row = choice == ListView.CHOICE_MODE_MULTIPLE ? android.R.layout.select_dialog_multichoice
                : choice == ListView.CHOICE_MODE_SINGLE ? android.R.layout.select_dialog_singlechoice : android.R.layout.select_dialog_item;
            ListAdapter a = adapter;
            if (a == null) {
                a = items != null ? new ArrayAdapter<CharSequence>(context, row, android.R.id.text1, items)
                    : new SimpleCursorAdapter(context, row, cursor, new String[] {label}, new int[] {android.R.id.text1}, 0);
            }
            final ListView l = new ListView(context);
            l.setDivider(null);
            l.setPadding(0, Theme.px(title == null && customTitle == null ? 8 : 0), 0, Theme.px(8));
            l.setChoiceMode(choice);
            l.setAdapter(a);
            if (choice == ListView.CHOICE_MODE_SINGLE && checked >= 0) {
                l.setItemChecked(checked, true);
                l.setSelection(checked);
            }
            for (int i = 0; marks != null && i < marks.length; i++) l.setItemChecked(i, marks[i]);
            if (mark != null) {
                int at = cursor.getColumnIndexOrThrow(mark);
                for (int i = 0; cursor.moveToPosition(i); i++) l.setItemChecked(i, cursor.getInt(at) == 1);
            }
            if (onSelect != null) l.setOnItemSelectedListener(onSelect);
            l.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                public void onItemClick(AdapterView<?> p, View v, int i, long id) {
                    if (choice == ListView.CHOICE_MODE_MULTIPLE) {
                        if (marks != null) marks[i] = l.isItemChecked(i);
                        if (onMark != null) onMark.onClick(d, i, l.isItemChecked(i));
                        return;
                    }
                    if (onPick != null) onPick.onClick(d, i);
                    if (choice == ListView.CHOICE_MODE_NONE) d.dismiss();
                }
            });
            return l;
        }

        public AlertDialog create() {
            AlertDialog d = new AlertDialog(base, theme);
            d.setTitle(title);
            d.icon = icon;
            d.customTitle = customTitle;
            d.message = message;
            d.custom = view;
            d.customLayout = layout;
            d.room = room;
            for (int i = 0; i < 3; i++) {
                d.labels[i] = labels[i];
                d.clicks[i] = clicks[i];
            }
            if (items != null || adapter != null || cursor != null) d.list = list(d);
            d.setCancelable(cancelable);
            if (!cancelable) d.setCanceledOnTouchOutside(false);
            d.setOnCancelListener(onCancel);
            d.setOnDismissListener(onDismiss);
            d.setOnKeyListener(onKey);
            return d;
        }

        public AlertDialog show() {
            AlertDialog d = create();
            d.show();
            return d;
        }
    }
}

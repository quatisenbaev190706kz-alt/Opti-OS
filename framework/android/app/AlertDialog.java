package android.app;

import android.content.Context;
import android.content.DialogInterface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import opti.Theme;

public class AlertDialog extends Dialog {
    private final LinearLayout body;
    private final TextView title, message;
    private final FrameLayout custom;
    private final LinearLayout buttons;
    private final Button[] button = new Button[3];

    protected AlertDialog(Context c) {
        this(c, 0);
    }

    protected AlertDialog(Context c, int theme) {
        super(c);
        body = new LinearLayout(c);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(0, Theme.px(20), 0, Theme.px(8));
        title = text(20);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        message = text(16);
        message.setTextColor(Theme.FAINT);
        custom = new FrameLayout(c);
        buttons = new LinearLayout(c);
        buttons.setGravity(Gravity.RIGHT);
        buttons.setPadding(Theme.px(8), Theme.px(4), Theme.px(8), 0);
        buttons.setVisibility(View.GONE);
        body.addView(custom, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        body.addView(buttons, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        // From left to right: neutral, negative, positive.
        for (int i = 2; i >= 0; i--) {
            Button b = button[i] = new Button(c);
            b.setBackground(null);
            b.setTextColor(Theme.ACCENT);
            b.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            b.setPadding(Theme.px(14), 0, Theme.px(14), 0);
            b.setVisibility(View.GONE);
            buttons.addView(b);
        }
        setContentView(body);
    }

    private TextView text(float size) {
        TextView t = new TextView(getContext());
        t.setTextSize(size);
        t.setPadding(Theme.px(24), 0, Theme.px(24), Theme.px(12));
        t.setVisibility(View.GONE);
        body.addView(t);
        return t;
    }

    private static void show(TextView t, CharSequence s) {
        t.setText(s);
        t.setVisibility(s == null || s.length() == 0 ? View.GONE : View.VISIBLE);
    }

    public void setTitle(CharSequence s) {
        show(title, s);
    }

    public void setMessage(CharSequence s) {
        show(message, s);
    }

    public void setView(View v) {
        custom.removeAllViews();
        custom.addView(v);
    }

    public Button getButton(int which) {
        return button[-1 - which];
    }

    public void setButton(final int which, CharSequence s, final OnClickListener l) {
        Button b = getButton(which);
        b.setText(s);
        b.setVisibility(View.VISIBLE);
        buttons.setVisibility(View.VISIBLE);
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (l != null) l.onClick(AlertDialog.this, which);
                dismiss();
            }
        });
    }

    public static class Builder {
        private final AlertDialog d;

        public Builder(Context c) {
            d = new AlertDialog(c);
        }

        public Builder(Context c, int theme) {
            this(c);
        }

        public Context getContext() {
            return d.getContext();
        }

        private String get(int id) {
            boolean ru = opti.Native.language().equals("ru");
            if (id == android.R.string.ok) return ru ? "ОК" : "OK";
            if (id == android.R.string.cancel) return ru ? "Отмена" : "Cancel";
            return d.getContext().getString(id);
        }

        public Builder setTitle(CharSequence s) {
            d.setTitle(s);
            return this;
        }

        public Builder setTitle(int id) {
            return setTitle(get(id));
        }

        public Builder setMessage(CharSequence s) {
            d.setMessage(s);
            return this;
        }

        public Builder setMessage(int id) {
            return setMessage(get(id));
        }

        public Builder setView(View v) {
            d.setView(v);
            return this;
        }

        public Builder setView(int layout) {
            return setView(d.getLayoutInflater().inflate(layout, d.custom, false));
        }

        public Builder setIcon(int id) {
            return this;
        }

        public Builder setCancelable(boolean on) {
            d.setCancelable(on);
            return this;
        }

        public Builder setPositiveButton(CharSequence s, OnClickListener l) {
            d.setButton(BUTTON_POSITIVE, s, l);
            return this;
        }

        public Builder setPositiveButton(int id, OnClickListener l) {
            return setPositiveButton(get(id), l);
        }

        public Builder setNegativeButton(CharSequence s, OnClickListener l) {
            d.setButton(BUTTON_NEGATIVE, s, l);
            return this;
        }

        public Builder setNegativeButton(int id, OnClickListener l) {
            return setNegativeButton(get(id), l);
        }

        public Builder setNeutralButton(CharSequence s, OnClickListener l) {
            d.setButton(BUTTON_NEUTRAL, s, l);
            return this;
        }

        public Builder setNeutralButton(int id, OnClickListener l) {
            return setNeutralButton(get(id), l);
        }

        public Builder setOnCancelListener(OnCancelListener l) {
            d.setOnCancelListener(l);
            return this;
        }

        public Builder setOnDismissListener(OnDismissListener l) {
            d.setOnDismissListener(l);
            return this;
        }

        public Builder setItems(CharSequence[] items, OnClickListener l) {
            return setAdapter(new ArrayAdapter<CharSequence>(d.getContext(), android.R.layout.simple_list_item_1, items), l);
        }

        public Builder setAdapter(ListAdapter a, final OnClickListener l) {
            ListView v = new ListView(d.getContext());
            v.setDivider(null);
            v.setPadding(Theme.px(8), 0, Theme.px(8), 0);
            v.setAdapter(a);
            v.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                public void onItemClick(AdapterView<?> parent, View v, int i, long id) {
                    if (l != null) l.onClick(d, i);
                    d.dismiss();
                }
            });
            d.custom.removeAllViews();
            d.custom.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return this;
        }

        public Builder setSingleChoiceItems(CharSequence[] items, int checked, final OnClickListener l) {
            android.widget.RadioGroup g = new android.widget.RadioGroup(d.getContext());
            g.setPadding(Theme.px(24), 0, Theme.px(24), 0);
            for (int i = 0; i < items.length; i++) {
                final int which = i;
                android.widget.RadioButton b = new android.widget.RadioButton(d.getContext());
                b.setText(items[i]);
                b.setChecked(i == checked);
                g.addView(b);
                b.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        if (l != null) l.onClick(d, which);
                    }
                });
            }
            return setView(g);
        }

        public Builder setMultiChoiceItems(CharSequence[] items, boolean[] checked, final OnMultiChoiceClickListener l) {
            LinearLayout g = new LinearLayout(d.getContext());
            g.setOrientation(LinearLayout.VERTICAL);
            g.setPadding(Theme.px(24), 0, Theme.px(24), 0);
            for (int i = 0; i < items.length; i++) {
                final int which = i;
                CheckBox b = new CheckBox(d.getContext());
                b.setText(items[i]);
                b.setChecked(checked != null && checked[i]);
                g.addView(b);
                b.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                    public void onCheckedChanged(CompoundButton v, boolean on) {
                        if (l != null) l.onClick(d, which, on);
                    }
                });
            }
            return setView(g);
        }

        public AlertDialog create() {
            return d;
        }

        public AlertDialog show() {
            d.show();
            return d;
        }
    }
}

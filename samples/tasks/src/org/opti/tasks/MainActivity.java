package org.opti.tasks;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int EDIT = 1;
    private static final int[] COLORS = {0xffc9d2d3, 0xff5aa2ff, 0xffe5484d};

    private EditText text;
    private TextView left;

    private final BaseAdapter adapter = new BaseAdapter() {
        @Override
        public int getCount() {
            return Task.ALL.size();
        }

        @Override
        public Object getItem(int i) {
            return Task.ALL.get(i);
        }

        @Override
        public long getItemId(int i) {
            return i;
        }

        @Override
        public View getView(int i, View old, ViewGroup parent) {
            View v = old != null ? old : getLayoutInflater().inflate(R.layout.row, parent, false);
            Task t = Task.ALL.get(i);
            CheckBox done = (CheckBox) v.findViewById(R.id.done);
            done.setOnCheckedChangeListener(null);
            done.setChecked(t.done);
            done.setOnCheckedChangeListener((b, on) -> {
                t.done = on;
                changed();
            });
            TextView title = (TextView) v.findViewById(R.id.title);
            title.setText(t.text);
            title.setAlpha(t.done ? 0.45f : 1);
            title.setPaintFlags(t.done ? title.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG : title.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
            ((ImageView) v.findViewById(R.id.star)).setVisibility(t.starred ? View.VISIBLE : View.GONE);
            v.findViewById(R.id.priority).setBackgroundColor(COLORS[t.priority]);
            return v;
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        text = (EditText) findViewById(R.id.text);
        left = (TextView) findViewById(R.id.left);
        Task.load(this);
        ListView list = (ListView) findViewById(R.id.list);
        list.setEmptyView(findViewById(R.id.empty));
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, v, i, id) -> startActivityForResult(new Intent(this, TaskActivity.class).putExtra("index", i), EDIT));
        list.setOnItemLongClickListener((parent, v, i, id) -> {
            String[] items = {getString(R.string.high), getString(R.string.normal), getString(R.string.low), getString(R.string.delete)};
            new AlertDialog.Builder(this).setTitle(Task.ALL.get(i).text).setItems(items, (d, which) -> {
                if (which == 3) Task.ALL.remove(i);
                else Task.ALL.get(i).priority = 2 - which;
                changed();
            }).show();
            return true;
        });
        findViewById(R.id.add).setOnClickListener(v -> add());
        text.setOnEditorActionListener((v, action, e) -> {
            add();
            return true;
        });
        changed();
    }

    private void add() {
        String s = text.getText().toString().trim();
        if (s.isEmpty()) return;
        Task.ALL.add(0, new Task(s));
        text.setText("");
        changed();
    }

    private void changed() {
        int open = 0;
        for (Task t : Task.ALL) if (!t.done) open++;
        left.setText(getString(R.string.left, open, Task.ALL.size()));
        adapter.notifyDataSetChanged();
        Task.save(this);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (request != EDIT || result != RESULT_OK) return;
        changed();
        Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show();
    }
}

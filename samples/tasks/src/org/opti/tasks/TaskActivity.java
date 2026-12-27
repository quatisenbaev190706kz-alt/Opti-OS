package org.opti.tasks;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

public class TaskActivity extends Activity {
    private static final int[] PRIORITY = {R.id.low, R.id.normal, R.id.high};

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.task);
        final Task task = Task.ALL.get(getIntent().getIntExtra("index", 0));
        final EditText text = (EditText) findViewById(R.id.text);
        final RadioGroup priority = (RadioGroup) findViewById(R.id.priority);
        final TextView percent = (TextView) findViewById(R.id.percent);
        final SeekBar progress = (SeekBar) findViewById(R.id.progress);
        final Switch starred = (Switch) findViewById(R.id.starred);
        text.setText(task.text);
        priority.check(PRIORITY[task.priority]);
        starred.setChecked(task.starred);
        percent.setText(getString(R.string.progress, task.progress));
        progress.setProgress(task.progress);
        progress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar b, int value, boolean fromUser) {
                percent.setText(getString(R.string.progress, value));
            }

            @Override
            public void onStartTrackingTouch(SeekBar b) {}

            @Override
            public void onStopTrackingTouch(SeekBar b) {}
        });
        findViewById(R.id.save).setOnClickListener(v -> {
            task.text = text.getText().toString().trim();
            for (int i = 0; i < 3; i++) if (PRIORITY[i] == priority.getCheckedRadioButtonId()) task.priority = i;
            task.progress = progress.getProgress();
            task.done |= task.progress == 100;
            task.starred = starred.isChecked();
            setResult(RESULT_OK);
            finish();
        });
        findViewById(R.id.delete).setOnClickListener(v -> new AlertDialog.Builder(this)
            .setMessage(R.string.delete_ask)
            .setPositiveButton(R.string.delete, (d, which) -> {
                Task.ALL.remove(task);
                setResult(RESULT_OK);
                finish();
            })
            .setNegativeButton(android.R.string.cancel, null)
            .show());
    }
}

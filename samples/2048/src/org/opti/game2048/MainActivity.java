package org.opti.game2048;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

public class MainActivity extends Activity implements BoardView.Listener {
    private final Board board = new Board(new Random());
    private final Deque<String> history = new ArrayDeque<>();
    private SharedPreferences prefs;
    private BoardView view;
    private TextView score, best;
    private View undo;
    private int record;
    private boolean celebrated;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        prefs = getSharedPreferences("game", MODE_PRIVATE);
        record = prefs.getInt("best", 0);
        celebrated = prefs.getBoolean("won", false);
        score = plate(R.id.score, R.string.score);
        best = plate(R.id.best, R.string.best);
        view = (BoardView) findViewById(R.id.board);
        undo = findViewById(R.id.undo);
        undo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                board.load(history.pop());
                show();
            }
        });
        if (!board.load(prefs.getString("board", null))) board.clear();
        view.setBoard(board, this);
        view.requestFocus();
        show();
    }

    private TextView plate(int id, int name) {
        View p = findViewById(id);
        ((TextView) p.findViewById(R.id.name)).setText(name);
        return (TextView) p.findViewById(R.id.value);
    }

    private void show() {
        record = Math.max(record, board.score);
        score.setText(String.valueOf(board.score));
        best.setText(String.valueOf(record));
        undo.setEnabled(!history.isEmpty());
        view.invalidate();
    }

    @Override
    public void onMove(int direction) {
        String before = board.save();
        if (!board.move(direction)) return;
        history.push(before);
        while (history.size() > 20) history.removeLast();
        view.animateMove();
        show();
        if (board.has(11) && !celebrated) {
            celebrated = true;
            ask(getString(R.string.won), getString(R.string.won_text), false);
        } else if (board.stuck()) {
            ask(getString(R.string.over), getString(R.string.over_text, board.score), true);
        }
    }

    private void ask(String title, String text, final boolean restartOnYes) {
        new AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(text)
            .setPositiveButton(R.string.yes, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int which) {
                    if (restartOnYes) newGame(null);
                }
            })
            .setNegativeButton(R.string.no, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int which) {
                    if (!restartOnYes) newGame(null);
                }
            })
            .show();
    }

    /** Named in the layout. */
    public void newGame(View v) {
        history.clear();
        celebrated = false;
        board.clear();
        show();
    }

    @Override
    protected void onPause() {
        super.onPause();
        prefs.edit().putString("board", board.save()).putInt("best", record).putBoolean("won", celebrated).apply();
    }
}

package org.opti.game2048;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

public class BoardView extends View {
    interface Listener {
        void onMove(int direction);
    }

    private static final int[] FILL = {
        0xffd3cdc1, 0xfffbf8f2, 0xfff6e8c8, 0xfff2b84b, 0xffee9540, 0xffe8674a, 0xffd8434e,
        0xffb93a72, 0xff8f3f97, 0xff5f46a8, 0xff3d3a8c, 0xff23356e, 0xff14203f};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private Board board;
    private Listener listener;
    private float downX, downY;
    private boolean swiped;
    /** 0 at the start of a move, 1 when all tiles are in place. */
    private float progress = 1;
    private ValueAnimator animator;

    public BoardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextAlign(Paint.Align.CENTER);
        setFocusable(true);
        setFocusableInTouchMode(true);
    }

    void setBoard(Board b, Listener l) {
        board = b;
        listener = l;
        invalidate();
    }

    void animateMove() {
        if (animator != null) animator.cancel();
        animator = ValueAnimator.ofFloat(0, 1);
        animator.setDuration(160);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator a) {
                progress = (Float) a.getAnimatedValue();
                invalidate();
            }
        });
        animator.start();
    }

    private void tile(Canvas c, float x, float y, float size, int value, float scale) {
        float half = size * scale / 2, cx = x + size / 2, cy = y + size / 2;
        box.set(cx - half, cy - half, cx + half, cy + half);
        paint.setColor(FILL[Math.min(value, FILL.length - 1)]);
        c.drawRoundRect(box, size * 0.12f, size * 0.12f, paint);
        if (value == 0) return;
        String s = String.valueOf(1 << value);
        paint.setColor(value < 4 ? 0xff2b2a33 : 0xffffffff);
        paint.setTextSize(size * scale * (s.length() < 3 ? 0.46f : s.length() == 3 ? 0.38f : 0.3f));
        c.drawText(s, cx, cy - (paint.ascent() + paint.descent()) / 2, paint);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (board == null) return;
        int n = Board.N;
        float side = Math.min(getWidth(), getHeight() - 24 * getResources().getDisplayMetrics().density);
        float gap = side * 0.025f, size = (side - gap * (n + 1)) / n;
        float left = (getWidth() - side) / 2, top = (getHeight() - side) / 2;
        paint.setColor(0xffbfb8aa);
        box.set(left, top, left + side, top + side);
        canvas.drawRoundRect(box, gap * 2, gap * 2, paint);
        for (int i = 0; i < n * n; i++) tile(canvas, left + gap + i % n * (size + gap), top + gap + i / n * (size + gap), size, 0, 1);

        if (progress < 1 && !board.slides.isEmpty()) {
            for (Board.Slide s : board.slides) {
                float x = s.from % n + (s.to % n - s.from % n) * progress, y = s.from / n + (s.to / n - s.from / n) * progress;
                tile(canvas, left + gap + x * (size + gap), top + gap + y * (size + gap), size, s.value, 1);
            }
            return;
        }
        for (int i = 0; i < n * n; i++) {
            if (board.cells[i] > 0) tile(canvas, left + gap + i % n * (size + gap), top + gap + i / n * (size + gap), size, board.cells[i], 1);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                downY = e.getY();
                swiped = false;
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dx = e.getX() - downX, dy = e.getY() - downY, far = 24 * getResources().getDisplayMetrics().density;
                if (swiped || Math.max(Math.abs(dx), Math.abs(dy)) < far) return true;
                swiped = true;
                listener.onMove(Math.abs(dx) > Math.abs(dy) ? dx < 0 ? Board.LEFT : Board.RIGHT : dy < 0 ? Board.UP : Board.DOWN);
                return true;
            }
        }
        return super.onTouchEvent(e);
    }

    @Override
    public boolean onKeyDown(int code, KeyEvent e) {
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_LEFT: listener.onMove(Board.LEFT); return true;
            case KeyEvent.KEYCODE_DPAD_UP: listener.onMove(Board.UP); return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT: listener.onMove(Board.RIGHT); return true;
            case KeyEvent.KEYCODE_DPAD_DOWN: listener.onMove(Board.DOWN); return true;
        }
        return super.onKeyDown(code, e);
    }
}

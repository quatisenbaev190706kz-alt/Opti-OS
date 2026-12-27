package org.opti.game2048;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The rules. Cells are numbered row by row; a cell holds the exponent of its tile, 0 if empty. */
final class Board {
    static final int N = 4;
    static final int LEFT = 0, UP = 1, RIGHT = 2, DOWN = 3;

    /** A tile that slid from one cell to another during a move. */
    static final class Slide {
        final int from, to, value;
        final boolean merged;

        Slide(int from, int to, int value, boolean merged) {
            this.from = from;
            this.to = to;
            this.value = value;
            this.merged = merged;
        }
    }

    final int[] cells = new int[N * N];
    int score;
    final List<Slide> slides = new ArrayList<>();
    int added = -1;
    private final Random random;

    Board(Random random) {
        this.random = random;
    }

    void clear() {
        java.util.Arrays.fill(cells, 0);
        score = 0;
        slides.clear();
        add();
        add();
    }

    private void add() {
        int free = 0;
        for (int c : cells) if (c == 0) free++;
        added = -1;
        if (free == 0) return;
        int k = random.nextInt(free);
        for (int i = 0; i < cells.length; i++) {
            if (cells[i] == 0 && k-- == 0) {
                cells[i] = random.nextInt(10) == 0 ? 2 : 1;
                added = i;
                return;
            }
        }
    }

    /** The i-th cell of a line, counted from the side the tiles move to. */
    private static int cell(int dir, int line, int i) {
        int k = dir == RIGHT || dir == DOWN ? N - 1 - i : i;
        return dir == LEFT || dir == RIGHT ? line * N + k : k * N + line;
    }

    /** False if nothing can move that way. */
    boolean move(int dir) {
        int[] next = new int[cells.length];
        List<Slide> moved = new ArrayList<>();
        int gain = 0;
        boolean any = false;
        for (int line = 0; line < N; line++) {
            int to = 0, last = 0;
            for (int i = 0; i < N; i++) {
                int from = cell(dir, line, i), v = cells[from];
                if (v == 0) continue;
                boolean merge = v == last;
                int target = cell(dir, line, merge ? to - 1 : to);
                if (merge) {
                    next[target] = v + 1;
                    gain += 1 << v + 1;
                    last = 0;
                } else {
                    next[target] = v;
                    last = v;
                    to++;
                }
                any |= from != target;
                moved.add(new Slide(from, target, v, merge));
            }
        }
        if (!any) return false;
        System.arraycopy(next, 0, cells, 0, cells.length);
        score += gain;
        slides.clear();
        slides.addAll(moved);
        add();
        return true;
    }

    boolean stuck() {
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                int v = cells[y * N + x];
                if (v == 0 || x + 1 < N && v == cells[y * N + x + 1] || y + 1 < N && v == cells[y * N + N + x]) return false;
            }
        }
        return true;
    }

    boolean has(int value) {
        for (int c : cells) if (c >= value) return true;
        return false;
    }

    String save() {
        StringBuilder b = new StringBuilder().append(score);
        for (int c : cells) b.append(' ').append(c);
        return b.toString();
    }

    boolean load(String s) {
        String[] p = s == null ? new String[0] : s.split(" ");
        if (p.length != cells.length + 1) return false;
        try {
            score = Integer.parseInt(p[0]);
            for (int i = 0; i < cells.length; i++) cells[i] = Integer.parseInt(p[i + 1]);
        } catch (NumberFormatException e) {
            return false;
        }
        slides.clear();
        added = -1;
        return true;
    }
}

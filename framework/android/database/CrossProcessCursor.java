package android.database;

public interface CrossProcessCursor extends Cursor {
    boolean onMove(int from, int to);
}

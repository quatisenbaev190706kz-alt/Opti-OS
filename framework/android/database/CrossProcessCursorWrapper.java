package android.database;

public class CrossProcessCursorWrapper extends CursorWrapper implements CrossProcessCursor {
    public CrossProcessCursorWrapper(Cursor c) {
        super(c);
    }

    public boolean onMove(int from, int to) {
        return !(mCursor instanceof CrossProcessCursor) || ((CrossProcessCursor) mCursor).onMove(from, to);
    }
}

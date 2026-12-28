package android.database;

import java.util.ArrayList;

public class MatrixCursor extends opti.Rows {
    private final String[] names;
    private final ArrayList<Object[]> rows = new ArrayList<Object[]>();

    public class RowBuilder {
        private final Object[] row;
        private int at;

        RowBuilder(Object[] row) {
            this.row = row;
        }

        public RowBuilder add(Object o) {
            if (at == row.length) throw new CursorIndexOutOfBoundsException("No more columns left.");
            row[at++] = o;
            return this;
        }

        public RowBuilder add(String name, Object o) {
            for (int i = 0; i < names.length; i++) if (names[i].equals(name)) row[i] = o;
            return this;
        }
    }

    public MatrixCursor(String[] names, int capacity) {
        this.names = names;
    }

    public MatrixCursor(String[] names) {
        this.names = names;
    }

    public RowBuilder newRow() {
        Object[] row = new Object[names.length];
        rows.add(row);
        return new RowBuilder(row);
    }

    public void addRow(Object[] l) {
        if (l.length != names.length) throw new IllegalArgumentException("columnNames.length = " + names.length + ", columnValues.length = " + l.length);
        rows.add(l.clone());
    }

    public void addRow(Iterable<?> l) {
        RowBuilder b = newRow();
        for (Object o : l) b.add(o);
        if (b.at < names.length) throw new IllegalArgumentException("columnValues.size() < columnNames.length");
    }

    public int getCount() {
        return rows.size();
    }

    public String[] getColumnNames() {
        return names;
    }

    protected Object value(int i) {
        return rows.get(mPos)[i];
    }
}

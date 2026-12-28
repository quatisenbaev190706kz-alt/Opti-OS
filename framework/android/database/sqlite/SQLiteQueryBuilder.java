package android.database.sqlite;

import android.database.Cursor;
import android.os.CancellationSignal;
import android.text.TextUtils;
import java.util.Map;
import java.util.Set;

public class SQLiteQueryBuilder {
    private Map<String, String> map;
    private String tables = "";
    private StringBuilder where;
    private boolean distinct, strict;
    private SQLiteDatabase.CursorFactory factory;

    public void setDistinct(boolean on) {
        distinct = on;
    }

    public String getTables() {
        return tables;
    }

    public void setTables(String s) {
        tables = s;
    }

    private StringBuilder where() {
        return where == null ? where = new StringBuilder("(") : where;
    }

    public void appendWhere(CharSequence s) {
        where().append(s);
    }

    public void appendWhereEscapeString(String s) {
        android.database.DatabaseUtils.appendEscapedSQLString(where(), s);
    }

    public void setProjectionMap(Map<String, String> m) {
        map = m;
    }

    public void setCursorFactory(SQLiteDatabase.CursorFactory f) {
        factory = f;
    }

    public void setStrict(boolean on) {
        strict = on;
    }

    public static String buildQueryString(boolean distinct, String tables, String[] columns, String where, String group, String having, String order, String limit) {
        if (TextUtils.isEmpty(group) && !TextUtils.isEmpty(having)) throw new IllegalArgumentException("HAVING clauses are only permitted when using a groupBy clause");
        StringBuilder b = new StringBuilder("SELECT ");
        if (distinct) b.append("DISTINCT ");
        if (columns != null && columns.length != 0) appendColumns(b, columns);
        else b.append("* ");
        b.append("FROM ").append(tables);
        clause(b, " WHERE ", where);
        clause(b, " GROUP BY ", group);
        clause(b, " HAVING ", having);
        clause(b, " ORDER BY ", order);
        clause(b, " LIMIT ", limit);
        return b.toString();
    }

    private static void clause(StringBuilder b, String name, String s) {
        if (!TextUtils.isEmpty(s)) b.append(name).append(s);
    }

    public static void appendColumns(StringBuilder b, String[] l) {
        for (int i = 0; i < l.length; i++) if (l[i] != null) b.append(i > 0 ? ", " : "").append(l[i]);
        b.append(' ');
    }

    public Cursor query(SQLiteDatabase d, String[] columns, String selection, String[] args, String group, String having, String order) {
        return query(d, columns, selection, args, group, having, order, null, null);
    }

    public Cursor query(SQLiteDatabase d, String[] columns, String selection, String[] args, String group, String having, String order, String limit) {
        return query(d, columns, selection, args, group, having, order, limit, null);
    }

    public Cursor query(SQLiteDatabase d, String[] columns, String selection, String[] args, String group, String having, String order, String limit, CancellationSignal c) {
        if (tables == null) return null;
        // On its own first: a selection that closes a bracket would get out of the condition.
        if (strict && !TextUtils.isEmpty(selection)) d.validateSql(buildQuery(columns, "(" + selection + ")", group, having, order, limit), c);
        return d.rawQueryWithFactory(factory, buildQuery(columns, selection, group, having, order, limit), args, SQLiteDatabase.findEditTable(tables), c);
    }

    public String buildQuery(String[] columns, String selection, String group, String having, String order, String limit) {
        StringBuilder w = new StringBuilder();
        boolean own = where != null && where.length() > 0;
        if (own) w.append(where).append(')');
        if (!TextUtils.isEmpty(selection)) w.append(own ? " AND " : "").append('(').append(selection).append(')');
        return buildQueryString(distinct, tables, columns(columns), w.toString(), group, having, order, limit);
    }

    @Deprecated
    public String buildQuery(String[] columns, String selection, String[] args, String group, String having, String order, String limit) {
        return buildQuery(columns, selection, group, having, order, limit);
    }

    private String[] columns(String[] l) {
        if (map == null) return l;
        if (l == null || l.length == 0) {
            Set<Map.Entry<String, String>> all = map.entrySet();
            String[] r = new String[all.size()];
            int n = 0;
            for (Map.Entry<String, String> e : all) if (!e.getKey().equals("_count")) r[n++] = e.getValue();
            return r;
        }
        String[] r = new String[l.length];
        for (int i = 0; i < l.length; i++) {
            r[i] = map.get(l[i]);
            if (r[i] == null && !strict && (l[i].contains(" AS ") || l[i].contains(" as "))) r[i] = l[i];
            if (r[i] == null) throw new IllegalArgumentException("Invalid column " + l[i]);
        }
        return r;
    }

    public String buildUnionSubQuery(String type, String[] union, Set<String> present, int computed, String value, String selection, String group, String having) {
        String[] l = new String[union.length];
        for (int i = 0; i < l.length; i++) l[i] = union[i].equals(type) ? "'" + value + "' AS " + type : i <= computed || present.contains(union[i]) ? union[i] : "NULL AS " + union[i];
        return buildQuery(l, selection, group, having, null, null);
    }

    @Deprecated
    public String buildUnionSubQuery(String type, String[] union, Set<String> present, int computed, String value, String selection, String[] args, String group, String having) {
        return buildUnionSubQuery(type, union, present, computed, value, selection, group, having);
    }

    public String buildUnionQuery(String[] parts, String order, String limit) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < parts.length; i++) b.append(i > 0 ? distinct ? " UNION " : " UNION ALL " : "").append(parts[i]);
        clause(b, " ORDER BY ", order);
        clause(b, " LIMIT ", limit);
        return b.toString();
    }
}

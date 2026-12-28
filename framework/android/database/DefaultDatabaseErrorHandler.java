package android.database;

import android.database.sqlite.SQLiteDatabase;
import android.util.Log;
import java.io.File;

public final class DefaultDatabaseErrorHandler implements DatabaseErrorHandler {
    public void onCorruption(SQLiteDatabase d) {
        Log.e("DefaultDatabaseErrorHandler", "Corruption reported by sqlite on database: " + d.getPath());
        d.close();
        if (d.getPath() != null && !d.getPath().equals(":memory:")) SQLiteDatabase.deleteDatabase(new File(d.getPath()));
    }
}

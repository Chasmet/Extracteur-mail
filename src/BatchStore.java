package com.sync30.extracteurmail;

import android.content.ContentValues;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

/** Associe seulement les nouveaux contacts à l'opération qui les a ajoutés. */
final class BatchStore {
    private BatchStore() {}

    static void migrate(SQLiteDatabase db) {
        db.beginTransaction();
        try {
            ensureColumn(db, "contacts");
            ensureColumn(db, "runs");
            db.execSQL("CREATE INDEX IF NOT EXISTS contacts_batch ON contacts(batch)");
            // Oublier le lien quand une entrée du journal est effacée ou dépasse les 50 dernières.
            db.execSQL("CREATE TRIGGER IF NOT EXISTS forget_batch AFTER DELETE ON runs "
                    + "WHEN OLD.batch IS NOT NULL BEGIN UPDATE contacts SET batch=NULL WHERE batch=OLD.batch; END");
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }

    private static void ensureColumn(SQLiteDatabase db, String table) {
        try (Cursor c = db.rawQuery("PRAGMA table_info(" + table + ")", null)) {
            while (c.moveToNext()) if ("batch".equalsIgnoreCase(c.getString(1))) return;
        }
        db.execSQL("ALTER TABLE " + table + " ADD COLUMN batch TEXT");
    }

    static void log(SQLiteDatabase db, String batch, String site, int added, int dupes, String reason) {
        ContentValues row = new ContentValues();
        row.put("batch",batch);
        row.put("site",site);
        row.put("added",added);
        row.put("dupes",dupes);
        row.put("finished",System.currentTimeMillis());
        row.put("reason",reason);
        db.insertOrThrow("runs",null,row);
        db.execSQL("DELETE FROM runs WHERE rowid NOT IN "
                + "(SELECT rowid FROM runs ORDER BY finished DESC, rowid DESC LIMIT 50)");
    }

    static synchronized void increment(SharedPreferences prefs) {
        prefs.edit().putInt("runs",prefs.getInt("runs",0)+1).apply();
    }
}

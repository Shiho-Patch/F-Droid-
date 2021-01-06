package de.storchp.fdroidbuildstatus;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import de.storchp.fdroidbuildstatus.model.App;

public class DbAdapter {

    private static final String TAG = de.storchp.fdroidbuildstatus.DbAdapter.class.getSimpleName();

    private static final String DATABASE_NAME = "fdroidbuildstatus.db";

    private static final String DATABASE_TABLE_APPS = "apps";
    private static final int DATABASE_VERSION = 1;

    private static final String CREATE_STATEMENT_APPS = "CREATE TABLE " + DATABASE_TABLE_APPS + " ("
            + Constants.APPS.ID + " TEXT PRIMARY KEY,"
            + Constants.APPS.FAVOURITE + " INTEGER)";

    private static final String DROP_STATEMENT_APPS = "DROP TABLE IF EXISTS " + DATABASE_TABLE_APPS;

    private final Context context;
    private DbOpenHelper dbHelper;
    private SQLiteDatabase db;

    public DbAdapter(final Context context) {
        this.context = context;
    }

    public void open() {
        dbHelper = new DbOpenHelper(context);
        db = dbHelper.getWritableDatabase();
    }

    public void close() {
        db.close();
        dbHelper.close();
    }

    public void toggleFavourite(final String id) {
        try (final Cursor cursor = db.query(DATABASE_TABLE_APPS, null, Constants.APPS.ID + "=?",
                new String[]{ String.valueOf(id)}, null, null, null)) {
            final ContentValues values = new ContentValues();
            if (cursor.moveToFirst()) {
                final int fav = cursor.getInt(cursor.getColumnIndex(Constants.APPS.FAVOURITE));
                values.put(Constants.APPS.FAVOURITE, fav == 0 ? 1 : 0);
                db.update(DATABASE_TABLE_APPS, values, Constants.APPS.ID + " = ?", new String[]{id});
                return;
            }
            values.put(Constants.APPS.ID, id);
            values.put(Constants.APPS.FAVOURITE, 1);
            db.insert(DATABASE_TABLE_APPS, null, values);
        }
    }

    public Map<String, App> getApps() {
        final Map<String, App> apps = new HashMap<>();
        try (final Cursor cursor = db.rawQuery("SELECT * FROM " + DATABASE_TABLE_APPS, null)) {
            while (cursor.moveToNext()) {
                final App app = createAppFromCursor(cursor);
                apps.put(app.getId(), app);
            }
        }

        return apps;
    }

    static class DbOpenHelper extends SQLiteOpenHelper {

        DbOpenHelper(final Context context) {
            super(context, DATABASE_NAME, null, DATABASE_VERSION);
        }

        @Override
        public void onCreate(final SQLiteDatabase db) {
            Log.i(TAG, "Creating database");
            db.execSQL(CREATE_STATEMENT_APPS);
            Log.i(TAG, "Database structure created.");
        }

        @Override
        public void onUpgrade(final SQLiteDatabase db, final int oldVersion, final int newVersion) {
            Log.w(TAG, "Upgrade database from version" + oldVersion + " to " + newVersion);
        }
    }

    @NonNull
    private App createAppFromCursor(@NonNull final Cursor cursor) {
        final App app = new App();
        app.setId(cursor.getString(cursor.getColumnIndex(Constants.APPS.ID)));
        app.setFavourite(cursor.getInt(cursor.getColumnIndex(Constants.APPS.FAVOURITE)) == 1);
        return app;
    }

}

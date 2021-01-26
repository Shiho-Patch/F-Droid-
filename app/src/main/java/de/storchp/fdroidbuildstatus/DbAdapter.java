package de.storchp.fdroidbuildstatus;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import androidx.annotation.NonNull;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import de.storchp.fdroidbuildstatus.model.App;
import de.storchp.fdroidbuildstatus.model.BuildItem;
import de.storchp.fdroidbuildstatus.model.BuildRun;
import de.storchp.fdroidbuildstatus.model.SuccessBuildItem;

public class DbAdapter {

    private static final String TAG = de.storchp.fdroidbuildstatus.DbAdapter.class.getSimpleName();

    private static final String DATABASE_NAME = "fdroidbuildstatus.db";

    private static final String DATABASE_TABLE_APPS = "apps";
    private static final String DATABASE_TABLE_BUILD_RUNS = "build_runs";
    private static final String DATABASE_TABLE_BUILDS = "builds";

    private static final int DATABASE_VERSION = 3;

    private static final String CREATE_STATEMENT_APPS = "CREATE TABLE " + DATABASE_TABLE_APPS + " ("
            + Constants.APPS.ID + " TEXT PRIMARY KEY,"
            + Constants.APPS.NAME + " TEXT,"
            + Constants.APPS.FAVOURITE + " INTEGER)";

    private static final String CREATE_STATEMENT_BUILD_RUNS = "CREATE TABLE " + DATABASE_TABLE_BUILD_RUNS + " ("
            + Constants.BUILD_RUNS.BUILD_RUN_TYPE + " TEXT PRIMARY KEY,"
            + Constants.BUILD_RUNS.START + " INTEGER,"
            + Constants.BUILD_RUNS.END + " INTEGER,"
            + Constants.BUILD_RUNS.LAST_MODIFIED + " INTEGER,"
            + Constants.BUILD_RUNS.LAST_UPDATED + " INTEGER)";

    private static final String CREATE_STATEMENT_BUILDS = "CREATE TABLE " + DATABASE_TABLE_BUILDS + " ("
            + Constants.BUILDS.BUILD_RUN_TYPE + " TEXT,"
            + Constants.BUILDS.ID + " TEXT,"
            + Constants.BUILDS.VERSION_CODE + " TEXT,"
            + Constants.BUILDS.VERSION + " TEXT,"
            + Constants.BUILDS.STATUS + " TEXT,"
            + Constants.BUILDS.ERROR + " TEXT,"
            + "PRIMARY KEY (" + Constants.BUILDS.BUILD_RUN_TYPE + ", " + Constants.BUILDS.ID + "))";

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

    public Map<String, App> getFavourites() {
        final Map<String, App> apps = new HashMap<>();
        try (final Cursor cursor = db.rawQuery("SELECT * FROM " + DATABASE_TABLE_APPS + " WHERE " + Constants.APPS.FAVOURITE + " = 1", null)) {
            while (cursor.moveToNext()) {
                final App app = createAppFromCursor(cursor);
                apps.put(app.getId(), app);
            }
        }
        return apps;
    }

    public void updateApps(final Set<SuccessBuildItem> successfulBuilds) {
        for (final SuccessBuildItem item : successfulBuilds) {
            try (final Cursor cursor = db.query(DATABASE_TABLE_APPS, null, Constants.APPS.ID + "=?",
                    new String[]{ String.valueOf(item.getId())}, null, null, null)) {
                final ContentValues values = new ContentValues();
                if (cursor.moveToFirst()) {
                    values.put(Constants.APPS.NAME, item.getAppName());
                    db.update(DATABASE_TABLE_APPS, values, Constants.APPS.ID + " = ?", new String[]{item.getId()});
                } else {
                    values.put(Constants.APPS.ID, item.getId());
                    values.put(Constants.APPS.NAME, item.getAppName());
                    values.put(Constants.APPS.FAVOURITE, 0);
                    db.insert(DATABASE_TABLE_APPS, null, values);
                }
            }
        }

    }

    public void saveBuildRun(final BuildRun buildRun) {
        Log.i(TAG, "Save new buildRun " + buildRun.getBuildRunType() + " " + buildRun.getLastModified());
        db.beginTransaction();

        db.delete(DATABASE_TABLE_BUILD_RUNS, Constants.BUILD_RUNS.BUILD_RUN_TYPE + "=?", new String[]{buildRun.getBuildRunType().name()});
        final ContentValues values = new ContentValues();
        values.put(Constants.BUILD_RUNS.BUILD_RUN_TYPE, buildRun.getBuildRunType().name());
        values.put(Constants.BUILD_RUNS.START, buildRun.getStartTimestamp());
        values.put(Constants.BUILD_RUNS.END, buildRun.getEndTimestamp());
        values.put(Constants.BUILD_RUNS.LAST_MODIFIED, buildRun.getLastModified().getTime());
        values.put(Constants.BUILD_RUNS.LAST_UPDATED, System.currentTimeMillis());
        db.insert(DATABASE_TABLE_BUILD_RUNS, null, values);

        db.delete(DATABASE_TABLE_BUILDS, Constants.BUILDS.BUILD_RUN_TYPE + "=?", new String[]{buildRun.getBuildRunType().name()});
        for (final BuildItem item : buildRun.getAllBuilds(false)) {
            final ContentValues values2 = new ContentValues();
            values2.put(Constants.BUILDS.BUILD_RUN_TYPE, item.getBuildRunType().name());
            values2.put(Constants.BUILDS.ID, item.getId());
            values2.put(Constants.BUILDS.VERSION, item.getCurrentVersion());
            values2.put(Constants.BUILDS.VERSION_CODE, item.getCurrentVersionCode());
            values2.put(Constants.BUILDS.STATUS, item.getStatus().name());
            values2.put(Constants.BUILDS.ERROR, item.getError());
            db.insert(DATABASE_TABLE_BUILDS, null, values2);
        }

        updateApps(buildRun.getSuccessfulBuilds());

        db.setTransactionSuccessful();
        db.endTransaction();
    }

    static class DbOpenHelper extends SQLiteOpenHelper {

        DbOpenHelper(final Context context) {
            super(context, DATABASE_NAME, null, DATABASE_VERSION);
        }

        @Override
        public void onCreate(final SQLiteDatabase db) {
            Log.i(TAG, "Creating database");
            db.execSQL(CREATE_STATEMENT_APPS);
            db.execSQL(CREATE_STATEMENT_BUILD_RUNS);
            db.execSQL(CREATE_STATEMENT_BUILDS);
            Log.i(TAG, "Database structure created.");
        }

        @Override
        public void onUpgrade(final SQLiteDatabase db, final int oldVersion, final int newVersion) {
            Log.w(TAG, "Upgrade database from version" + oldVersion + " to " + newVersion);
            db.beginTransaction();

            if (oldVersion < 2) {
                db.execSQL("ALTER TABLE " + DATABASE_TABLE_APPS + " ADD COLUMN " + Constants.APPS.NAME + " TEXT");
            }
            if (oldVersion < 3) {
                db.execSQL(CREATE_STATEMENT_BUILD_RUNS);
                db.execSQL(CREATE_STATEMENT_BUILDS);
            }
            db.setTransactionSuccessful();
            db.endTransaction();
        }
    }

    @NonNull
    private App createAppFromCursor(@NonNull final Cursor cursor) {
        final App app = new App();
        app.setId(cursor.getString(cursor.getColumnIndex(Constants.APPS.ID)));
        app.setName(cursor.getString(cursor.getColumnIndex(Constants.APPS.NAME)));
        app.setFavourite(cursor.getInt(cursor.getColumnIndex(Constants.APPS.FAVOURITE)) == 1);
        return app;
    }

}

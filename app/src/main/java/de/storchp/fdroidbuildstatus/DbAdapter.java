package de.storchp.fdroidbuildstatus;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import androidx.annotation.NonNull;

import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import de.storchp.fdroidbuildstatus.model.App;
import de.storchp.fdroidbuildstatus.model.BuildItem;
import de.storchp.fdroidbuildstatus.model.BuildRun;
import de.storchp.fdroidbuildstatus.model.BuildRunType;
import de.storchp.fdroidbuildstatus.model.BuildStatus;
import de.storchp.fdroidbuildstatus.model.FailedBuildItem;
import de.storchp.fdroidbuildstatus.model.SuccessBuildItem;
import de.storchp.fdroidbuildstatus.model.Update;

public class DbAdapter {

    private static final String TAG = de.storchp.fdroidbuildstatus.DbAdapter.class.getSimpleName();

    private static final String DISABLED = "disabled";
    private static final String NEEDS_UPDATE = "needs_update";

    private static final String DATABASE_NAME = "fdroidbuildstatus.db";

    private static final String DATABASE_TABLE_APPS = "apps";
    private static final String DATABASE_TABLE_BUILD_RUNS = "build_runs";
    private static final String DATABASE_TABLE_BUILDS = "builds";
    private static final String DATABASE_TABLE_DISABLED = "disabled";
    private static final String DATABASE_TABLE_NEEDS_UPDATE = "needs_update";

    private static final int DATABASE_VERSION = 9;

    private static final String CREATE_STATEMENT_APPS = "CREATE TABLE " + DATABASE_TABLE_APPS + " ("
            + Constants.APPS.ID + " TEXT PRIMARY KEY,"
            + Constants.APPS.NAME + " TEXT,"
            + Constants.APPS.FAVOURITE + " INTEGER)";

    private static final String CREATE_STATEMENT_BUILD_RUNS = "CREATE TABLE " + DATABASE_TABLE_BUILD_RUNS + " ("
            + Constants.BUILD_RUNS.BUILD_RUN_TYPE + " TEXT PRIMARY KEY,"
            + Constants.BUILD_RUNS.START + " INTEGER,"
            + "\"" + Constants.BUILD_RUNS.END + "\"" + " INTEGER,"
            + Constants.BUILD_RUNS.LAST_MODIFIED + " INTEGER,"
            + Constants.BUILD_RUNS.LAST_UPDATED + " INTEGER,"
            + Constants.BUILD_RUNS.MAX_BUILD_TIME_REACHED + " INTEGER,"
            + Constants.BUILD_RUNS.SUBCOMMAND + " TEXT,"
            + Constants.BUILD_RUNS.DATA_COMMIT_ID + " TEXT)";

    private static final String CREATE_STATEMENT_BUILDS = "CREATE TABLE " + DATABASE_TABLE_BUILDS + " ("
            + Constants.BUILDS.BUILD_RUN_TYPE + " TEXT,"
            + Constants.BUILDS.ID + " TEXT,"
            + Constants.BUILDS.VERSION_CODE + " TEXT,"
            + Constants.BUILDS.VERSION + " TEXT,"
            + Constants.BUILDS.STATUS + " TEXT,"
            + Constants.BUILDS.LOG + " TEXT,"
            + Constants.BUILDS.METADATA_PATH + " TEXT,"
            + Constants.BUILDS.SOURCE_CODE + " TEXT,"
            + "PRIMARY KEY (" + Constants.BUILDS.BUILD_RUN_TYPE + ", " + Constants.BUILDS.ID + ", " + Constants.BUILDS.VERSION_CODE + "))";

    private static final String CREATE_STATEMENT_DISABLED = "CREATE TABLE " + DATABASE_TABLE_DISABLED + " ("
            + Constants.APPS.ID + " TEXT PRIMARY KEY)";

    private static final String CREATE_STATEMENT_NEEDS_UPDATE = "CREATE TABLE " + DATABASE_TABLE_NEEDS_UPDATE + " ("
            + Constants.APPS.ID + " TEXT PRIMARY KEY)";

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

    @NonNull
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

    @NonNull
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

    @NonNull
    private App createAppFromCursor(@NonNull final Cursor cursor) {
        final App app = new App();
        app.setId(cursor.getString(cursor.getColumnIndex(Constants.APPS.ID)));
        app.setName(cursor.getString(cursor.getColumnIndex(Constants.APPS.NAME)));
        app.setFavourite(cursor.getInt(cursor.getColumnIndex(Constants.APPS.FAVOURITE)) == 1);
        return app;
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
        final ContentValues valuesBuildRun = new ContentValues();
        valuesBuildRun.put(Constants.BUILD_RUNS.BUILD_RUN_TYPE, buildRun.getBuildRunType().name());
        valuesBuildRun.put(Constants.BUILD_RUNS.START, buildRun.getStartTimestamp());
        valuesBuildRun.put(Constants.BUILD_RUNS.END, buildRun.getEndTimestamp());
        valuesBuildRun.put(Constants.BUILD_RUNS.LAST_MODIFIED, buildRun.getLastModified().getTime());
        valuesBuildRun.put(Constants.BUILD_RUNS.LAST_UPDATED, System.currentTimeMillis());
        valuesBuildRun.put(Constants.BUILD_RUNS.MAX_BUILD_TIME_REACHED, buildRun.isMaxBuildTimeReached() ? 1 : 0);
        valuesBuildRun.put(Constants.BUILD_RUNS.SUBCOMMAND, buildRun.getSubcommand());
        valuesBuildRun.put(Constants.BUILD_RUNS.DATA_COMMIT_ID, buildRun.getFdroiddata().getCommitId());
        db.insert(DATABASE_TABLE_BUILD_RUNS, null, valuesBuildRun);

        db.delete(DATABASE_TABLE_BUILDS, Constants.BUILDS.BUILD_RUN_TYPE + "=?", new String[]{buildRun.getBuildRunType().name()});
        final Set<BuildItem> mergedBuildItems = new HashSet<>(buildRun.getFailedBuilds());
        mergedBuildItems.addAll(buildRun.getSuccessfulBuildIds()); // add successful builds if not already contained with same versionCode
        for (BuildItem item : mergedBuildItems) {
            if (item.getId() == null) {
                continue;
            }
            final ContentValues valuesBuild = new ContentValues();
            valuesBuild.put(Constants.BUILDS.BUILD_RUN_TYPE, item.getBuildRunType().name());
            valuesBuild.put(Constants.BUILDS.ID, item.getId());
            valuesBuild.put(Constants.BUILDS.VERSION, item.getCurrentVersion());
            valuesBuild.put(Constants.BUILDS.STATUS, item.getStatus().name());
            valuesBuild.put(Constants.BUILDS.LOG, item.getLog());


            if (item.getStatus() == BuildStatus.SUCCESS) {
                for (final BuildItem successItem : buildRun.getSuccessfulBuilds()) {
                    if (successItem.equals(item)) {
                        item = successItem; // overwrite item with details from SuccessfulBuilds
                    }
                }
            }
            valuesBuild.put(Constants.BUILDS.VERSION_CODE, item.getCurrentVersionCode());
            valuesBuild.put(Constants.BUILDS.METADATA_PATH, item.getMetadatapath());
            valuesBuild.put(Constants.BUILDS.SOURCE_CODE, item.getSourceCode());
            db.insert(DATABASE_TABLE_BUILDS, null, valuesBuild);
        }

        updateApps(buildRun.getSuccessfulBuilds());

        db.setTransactionSuccessful();
        db.endTransaction();
    }

    @NonNull
    public Map<BuildRunType, BuildRun> loadBuildRuns(final Set<BuildRunType> buildRunTypes, final boolean joinBuilds) {
        final Map<BuildRunType, BuildRun> buildRuns = new HashMap<>();

        try (final Cursor cursorBuildRuns = db.rawQuery("SELECT * FROM " + DATABASE_TABLE_BUILD_RUNS + " WHERE " + Constants.BUILD_RUNS.BUILD_RUN_TYPE + " IN (" + makePlaceholders(buildRunTypes.size()) + ")", toArray(buildRunTypes))) {
            while (cursorBuildRuns.moveToNext()) {
                final BuildRun buildRun = createBuildRunFromCursor(cursorBuildRuns);
                buildRuns.put(buildRun.getBuildRunType(), buildRun);

                if (joinBuilds) {
                    try (final Cursor cursorBuilds = db.rawQuery("SELECT b." + Constants.BUILDS.BUILD_RUN_TYPE
                            + ", b." + Constants.BUILDS.ID
                            + ", b." + Constants.BUILDS.STATUS
                            + ", b." + Constants.BUILDS.VERSION
                            + ", b." + Constants.BUILDS.VERSION_CODE
                            + ", b." + Constants.BUILDS.METADATA_PATH
                            + ", b." + Constants.BUILDS.SOURCE_CODE
                            + ", a." + Constants.APPS.NAME
                            + ", a." + Constants.APPS.FAVOURITE
                            + ", r." + Constants.BUILD_RUNS.DATA_COMMIT_ID
                            + ", d." + Constants.DISABLED.ID + " AS " + DISABLED
                            + ", n." + Constants.NEEDS_UPDATE.ID + " AS " + NEEDS_UPDATE
                            + " FROM " + DATABASE_TABLE_BUILDS + " b "
                            + " LEFT JOIN " + DATABASE_TABLE_APPS + " a ON b." + Constants.BUILDS.ID + " = a." + Constants.APPS.ID
                            + " LEFT JOIN " + DATABASE_TABLE_BUILD_RUNS + " r ON r." + Constants.BUILD_RUNS.BUILD_RUN_TYPE + " = b." + Constants.BUILD_RUNS.BUILD_RUN_TYPE
                            + " LEFT JOIN " + DATABASE_TABLE_DISABLED + " d ON d." + Constants.DISABLED.ID + " = b." + Constants.BUILDS.ID
                            + " LEFT JOIN " + DATABASE_TABLE_NEEDS_UPDATE + " n ON n." + Constants.NEEDS_UPDATE.ID + " = b." + Constants.BUILDS.ID
                            + " WHERE b." + Constants.BUILDS.BUILD_RUN_TYPE + " = ?", new String[]{buildRun.getBuildRunType().name()})) {
                        while (cursorBuilds.moveToNext()) {
                            final BuildItem buildItem = createBuildItemFromCursor(cursorBuilds);
                            if (buildItem instanceof SuccessBuildItem) {
                                buildRun.getSuccessfulBuilds().add((SuccessBuildItem) buildItem);
                            } else if (buildItem instanceof FailedBuildItem) {
                                buildRun.getFailedBuilds().add((FailedBuildItem) buildItem);
                            }
                        }
                    }
                }
            }
        }

        return buildRuns;
    }

    private String[] toArray(final Set<BuildRunType> buildRunTypes) {
        final String[] array = new String[buildRunTypes.size()];
        int i = 0;
        for (final BuildRunType buildRunType : buildRunTypes) {
            array[i] = buildRunType.name();
            i++;
        }
        return array;
    }

    private String makePlaceholders(final int len) {
        if (len < 1) {
            // It will lead to an invalid query anyway ..
            throw new RuntimeException("No placeholders");
        } else {
            final StringBuilder sb = new StringBuilder(len * 2 - 1);
            sb.append("?");
            for (int i = 1; i < len; i++) {
                sb.append(",?");
            }
            return sb.toString();
        }
    }

    @NonNull
    private BuildItem createBuildItemFromCursor(final Cursor cursor) {
        final BuildStatus status = BuildStatus.valueOf(cursor.getString(cursor.getColumnIndex(Constants.BUILDS.STATUS)));
        final BuildItem buildItem;
        switch (status) {
            case SUCCESS:
                buildItem = new SuccessBuildItem();
                break;
            case FAILED:
                buildItem = new FailedBuildItem();
                break;
            default:
                buildItem = new BuildItem();
        }
        final int logIndex = cursor.getColumnIndex(Constants.BUILDS.LOG);
        if (logIndex >= 0) {
            buildItem.setLog(cursor.getString(logIndex));
        }
        buildItem.setBuildRunType(BuildRunType.valueOf(cursor.getString(cursor.getColumnIndex(Constants.BUILDS.BUILD_RUN_TYPE))));
        buildItem.setId(cursor.getString(cursor.getColumnIndex(Constants.BUILDS.ID)));
        buildItem.setName(cursor.getString(cursor.getColumnIndex(Constants.APPS.NAME)));
        buildItem.setCurrentVersion(cursor.getString(cursor.getColumnIndex(Constants.BUILDS.VERSION)));
        buildItem.setCurrentVersionCode(cursor.getString(cursor.getColumnIndex(Constants.BUILDS.VERSION_CODE)));
        buildItem.setFavourite(cursor.getInt(cursor.getColumnIndex(Constants.APPS.FAVOURITE)) == 1);
        buildItem.setMetadatapath(cursor.getString(cursor.getColumnIndex(Constants.BUILDS.METADATA_PATH)));
        buildItem.setDataCommitId(cursor.getString(cursor.getColumnIndex(Constants.BUILD_RUNS.DATA_COMMIT_ID)));
        buildItem.setSourceCode(cursor.getString(cursor.getColumnIndex(Constants.BUILDS.SOURCE_CODE)));
        buildItem.setDisabled(!cursor.isNull(cursor.getColumnIndex(DISABLED)));
        buildItem.setNeedsUpdate(!cursor.isNull(cursor.getColumnIndex(NEEDS_UPDATE)));
        return buildItem;
    }

    @NonNull
    private BuildRun createBuildRunFromCursor(final Cursor cursor) {
        final BuildRun buildRun = new BuildRun();
        buildRun.setBuildRunType(BuildRunType.valueOf(cursor.getString(cursor.getColumnIndex(Constants.BUILD_RUNS.BUILD_RUN_TYPE))));
        buildRun.setStartTimestamp(cursor.getLong(cursor.getColumnIndex(Constants.BUILD_RUNS.START)));
        buildRun.setEndTimestamp(cursor.getLong(cursor.getColumnIndex(Constants.BUILD_RUNS.END)));
        buildRun.setLastModified(new Date(cursor.getLong(cursor.getColumnIndex(Constants.BUILD_RUNS.LAST_MODIFIED))));
        buildRun.setLastUpdated(new Date(cursor.getLong(cursor.getColumnIndex(Constants.BUILD_RUNS.LAST_UPDATED))));
        buildRun.setMaxBuildTimeReached(cursor.getInt(cursor.getColumnIndex(Constants.BUILD_RUNS.MAX_BUILD_TIME_REACHED)) == 1);
        buildRun.setSubcommand(cursor.getString(cursor.getColumnIndex(Constants.BUILD_RUNS.SUBCOMMAND)));
        buildRun.getFdroiddata().setCommitId(cursor.getString(cursor.getColumnIndex(Constants.BUILD_RUNS.DATA_COMMIT_ID)));
        return buildRun;
    }

    public BuildItem loadBuildItem(final String id, final String versionCode) {
        BuildItem buildItem = null;
        if (id == null) {
            return buildItem;
        }
        if (versionCode == null) {
            try (final Cursor cursor = db.rawQuery("SELECT * FROM " + DATABASE_TABLE_APPS + " WHERE " + Constants.APPS.ID + " = ?", new String[]{id})) {
                if (cursor.moveToFirst()) {
                    final App app = createAppFromCursor(cursor);
                    buildItem = new BuildItem(app);
                }
            }
            return buildItem;
        }
        try (final Cursor cursor = db.rawQuery("SELECT b." + Constants.BUILDS.BUILD_RUN_TYPE
                                            + ", b." + Constants.BUILDS.ID
                                            + ", b." + Constants.BUILDS.STATUS
                                            + ", b." + Constants.BUILDS.VERSION
                                            + ", b." + Constants.BUILDS.VERSION_CODE
                                            + ", b." + Constants.BUILDS.METADATA_PATH
                                            + ", b." + Constants.BUILDS.SOURCE_CODE
                                            + ", b." + Constants.BUILDS.LOG
                                            + ", a." + Constants.APPS.NAME
                                            + ", a." + Constants.APPS.FAVOURITE
                                            + ", r." + Constants.BUILD_RUNS.DATA_COMMIT_ID
                                            + ", d." + Constants.DISABLED.ID + " AS " + DISABLED
                                            + ", n." + Constants.NEEDS_UPDATE.ID + " AS " + NEEDS_UPDATE
                + " FROM " + DATABASE_TABLE_BUILDS + " b "
                + " LEFT JOIN " + DATABASE_TABLE_APPS + " a ON b." + Constants.BUILDS.ID + " = a." + Constants.APPS.ID
                + " LEFT JOIN " + DATABASE_TABLE_BUILD_RUNS + " r ON r." + Constants.BUILD_RUNS.BUILD_RUN_TYPE + " = b." + Constants.BUILD_RUNS.BUILD_RUN_TYPE
                + " LEFT JOIN " + DATABASE_TABLE_DISABLED + " d ON d." + Constants.DISABLED.ID + " = b." + Constants.BUILDS.ID
                + " LEFT JOIN " + DATABASE_TABLE_NEEDS_UPDATE + " n ON n." + Constants.NEEDS_UPDATE.ID + " = b." + Constants.BUILDS.ID
                + " WHERE b." + Constants.BUILDS.ID + " = ? AND b." + Constants.BUILDS.VERSION_CODE + " = ?", new String[]{id, versionCode})) {
            while (cursor.moveToNext()) {
                final BuildItem item = createBuildItemFromCursor(cursor);
                if (buildItem == null) {
                    buildItem = item;
                } else if (item.getBuildRunType() == BuildRunType.RUNNING) {
                    buildItem = item; // prefer newer running buildItem
                }
            }
        }
        return buildItem;
    }

    public void updateBuildLog(final String id, final String versionCode, final String log) {
        final ContentValues values = new ContentValues();
        values.put(Constants.BUILDS.LOG, log);
        db.update(DATABASE_TABLE_BUILDS, values, Constants.BUILDS.ID + " = ? AND " + Constants.BUILDS.VERSION_CODE + " = ?", new String[]{id, versionCode});
    }

    public void saveUpdate(final Update update) {
        Log.i(TAG, "Save new update disabled = " + update.getDisabled().size() + ", needs update = " + update.getNeedsUpdate().size());
        db.beginTransaction();

        db.delete(DATABASE_TABLE_DISABLED, null, null);
        for (final String disabledId : update.getDisabled()) {
            final ContentValues values = new ContentValues();
            values.put(Constants.DISABLED.ID, disabledId);
            db.insert(DATABASE_TABLE_DISABLED, null, values);
        }

        db.delete(DATABASE_TABLE_NEEDS_UPDATE, null, null);
        for (final String disabledId : update.getNeedsUpdate()) {
            final ContentValues values = new ContentValues();
            values.put(Constants.NEEDS_UPDATE.ID, disabledId);
            db.insert(DATABASE_TABLE_NEEDS_UPDATE, null, values);
        }

        db.setTransactionSuccessful();
        db.endTransaction();
    }

    public boolean isDisabled(final String id) {
        try (final Cursor cursor = db.rawQuery("SELECT * FROM " + DATABASE_TABLE_DISABLED + " WHERE " + Constants.DISABLED.ID + " = ?", new String[]{id})) {
            return cursor.moveToFirst();
        }
    }

    public boolean isNeedsUpdate(final String id) {
        try (final Cursor cursor = db.rawQuery("SELECT * FROM " + DATABASE_TABLE_NEEDS_UPDATE + " WHERE " + Constants.NEEDS_UPDATE.ID + " = ?", new String[]{id})) {
            return cursor.moveToFirst();
        }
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
            db.execSQL(CREATE_STATEMENT_DISABLED);
            db.execSQL(CREATE_STATEMENT_NEEDS_UPDATE);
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
            if (oldVersion == 3) {
                db.execSQL("ALTER TABLE " + DATABASE_TABLE_BUILD_RUNS + " ADD COLUMN " + Constants.BUILD_RUNS.MAX_BUILD_TIME_REACHED + " INTEGER");
            }
            if (oldVersion >= 3 && oldVersion < 5) {
                db.execSQL("ALTER TABLE " + DATABASE_TABLE_BUILD_RUNS + " ADD COLUMN " + Constants.BUILD_RUNS.SUBCOMMAND + " TEXT");
            }
            if (oldVersion >= 3 && oldVersion < 6) {
                db.execSQL("ALTER TABLE " + DATABASE_TABLE_BUILD_RUNS + " ADD COLUMN " + Constants.BUILD_RUNS.DATA_COMMIT_ID + " TEXT");
                db.execSQL("ALTER TABLE " + DATABASE_TABLE_BUILDS + " ADD COLUMN " + Constants.BUILDS.METADATA_PATH + " TEXT");
            }
            if (oldVersion >= 3 && oldVersion < 7) {
                db.execSQL("ALTER TABLE " + DATABASE_TABLE_BUILDS + " ADD COLUMN " + Constants.BUILDS.SOURCE_CODE + " TEXT");
            }
            if (oldVersion < 9) {
                if (!isTableExists(db, DATABASE_TABLE_DISABLED)) {
                    db.execSQL(CREATE_STATEMENT_DISABLED);
                }
                if (!isTableExists(db, DATABASE_TABLE_NEEDS_UPDATE)) {
                    db.execSQL(CREATE_STATEMENT_NEEDS_UPDATE);
                }
            }
            db.setTransactionSuccessful();
            db.endTransaction();
        }

        public boolean isTableExists(final SQLiteDatabase db, final String tableName) {
            try (final Cursor cursor = db.rawQuery("SELECT DISTINCT tbl_name FROM sqlite_master WHERE tbl_name = ?", new String[]{tableName})) {
                if(cursor!=null) {
                    return cursor.getCount() > 0;
                }
                return false;
            }
        }

    }

}

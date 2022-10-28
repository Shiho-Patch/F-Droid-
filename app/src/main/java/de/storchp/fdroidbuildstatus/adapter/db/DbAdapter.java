package de.storchp.fdroidbuildstatus.adapter.db;

import static de.storchp.fdroidbuildstatus.adapter.db.DbConstants.DATABASE_TABLE_APPS;
import static de.storchp.fdroidbuildstatus.adapter.db.DbConstants.DATABASE_TABLE_BUILDS;
import static de.storchp.fdroidbuildstatus.adapter.db.DbConstants.DATABASE_TABLE_BUILD_RUNS;
import static de.storchp.fdroidbuildstatus.adapter.db.DbConstants.DATABASE_TABLE_NOTIFICATIONS;
import static de.storchp.fdroidbuildstatus.adapter.db.DbConstants.DATABASE_TABLE_VERSIONS;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import de.storchp.fdroidbuildstatus.adapter.fdroid.BuildItem;
import de.storchp.fdroidbuildstatus.adapter.fdroid.FdroidBuildRun;
import de.storchp.fdroidbuildstatus.adapter.fdroid.Index;
import de.storchp.fdroidbuildstatus.adapter.fdroid.SuccessBuildItem;
import de.storchp.fdroidbuildstatus.adapter.fdroid.Update;
import de.storchp.fdroidbuildstatus.adapter.gitlab.Metadata;
import de.storchp.fdroidbuildstatus.model.App;
import de.storchp.fdroidbuildstatus.model.AppBuild;
import de.storchp.fdroidbuildstatus.model.AppNotification;
import de.storchp.fdroidbuildstatus.model.BuildRun;
import de.storchp.fdroidbuildstatus.model.BuildRunType;
import de.storchp.fdroidbuildstatus.model.BuildStatus;

public class DbAdapter {

    private static final String TAG = DbAdapter.class.getSimpleName();

    private final Context context;
    private DbOpenHelper dbHelper;
    private SQLiteDatabase db;

    public DbAdapter(Context context) {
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

    public void toggleFavourite(String id) {
        try (Cursor cursor = db.query(DATABASE_TABLE_APPS, null, DbConstants.APPS.ID + "=?",
                new String[]{String.valueOf(id)}, null, null, null)) {
            ContentValues values = new ContentValues();
            if (cursor.moveToFirst()) {
                int fav = cursor.getInt(cursor.getColumnIndexOrThrow(DbConstants.APPS.FAVOURITE));
                values.put(DbConstants.APPS.FAVOURITE, fav == 0 ? 1 : 0);
                db.update(DATABASE_TABLE_APPS, values, DbConstants.APPS.ID + " = ?", new String[]{id});
                return;
            }
            values.put(DbConstants.APPS.ID, id);
            values.put(DbConstants.APPS.FAVOURITE, 1);
            db.insert(DATABASE_TABLE_APPS, null, values);
        }
    }

    @NonNull
    public Map<String, de.storchp.fdroidbuildstatus.model.App> getFavourites() {
        var apps = new HashMap<String, de.storchp.fdroidbuildstatus.model.App>();
        try (Cursor cursor = db.rawQuery("SELECT * FROM " + DATABASE_TABLE_APPS + " WHERE " + DbConstants.APPS.FAVOURITE + " = 1", null)) {
            while (cursor.moveToNext()) {
                var app = createAppFromCursor(cursor);
                apps.put(app.getId(), app);
            }
        }
        return apps;
    }

    @NonNull
    private de.storchp.fdroidbuildstatus.model.App createAppFromCursor(@NonNull Cursor cursor) {
        return de.storchp.fdroidbuildstatus.model.App.builder()
                .id(cursor.getString(cursor.getColumnIndexOrThrow(DbConstants.APPS.ID)))
                .name(cursor.getString(cursor.getColumnIndexOrThrow(DbConstants.APPS.NAME)))
                .favourite(cursor.getInt(cursor.getColumnIndexOrThrow(DbConstants.APPS.FAVOURITE)) == 1)
                .disabled(cursor.getInt(cursor.getColumnIndexOrThrow(DbConstants.APPS.DISABLED)) == 1)
                .needsUpdate(cursor.getInt(cursor.getColumnIndexOrThrow(DbConstants.APPS.NEEDS_UPDATE)) == 1)
                .sourceCode(cursor.getString(cursor.getColumnIndexOrThrow(DbConstants.APPS.SOURCE_CODE)))
                .build();
    }

    public void updateApps(Set<SuccessBuildItem> successfulBuilds) {
        for (SuccessBuildItem item : successfulBuilds) {
            try (Cursor cursor = db.query(DATABASE_TABLE_APPS, null, DbConstants.APPS.ID + "=?",
                    new String[]{String.valueOf(item.getId())}, null, null, null)) {
                var values = new ContentValues();
                if (cursor.moveToFirst()) {
                    if (item.hasProperName()) {
                        values.put(DbConstants.APPS.NAME, item.getAppName());
                        if (item.getSourceCode() != null) {
                            values.put(DbConstants.APPS.SOURCE_CODE, item.getSourceCode());
                        }
                        db.update(DATABASE_TABLE_APPS, values, DbConstants.APPS.ID + " = ?", new String[]{item.getId()});
                    }
                } else {
                    values.put(DbConstants.APPS.ID, item.getId());
                    values.put(DbConstants.APPS.NAME, item.getAppName());
                    values.put(DbConstants.APPS.SOURCE_CODE, item.getSourceCode());
                    db.insert(DATABASE_TABLE_APPS, null, values);
                }
            }
        }
    }

    public void updateApps(Collection<Index.App> apps) {
        for (Index.App app : apps) {
            try (Cursor cursor = db.query(DATABASE_TABLE_APPS, null, DbConstants.APPS.ID + "=?",
                    new String[]{String.valueOf(app.getPackageName())}, null, null, null)) {
                var values = new ContentValues();
                if (cursor.moveToFirst()) {
                    values.put(DbConstants.APPS.NAME, app.getAppName());
                    if (app.getSourceCode() != null) {
                        values.put(DbConstants.APPS.SOURCE_CODE, app.getSourceCode());
                    }
                    db.update(DATABASE_TABLE_APPS, values, DbConstants.APPS.ID + " = ?", new String[]{app.getPackageName()});
                } else {
                    values.put(DbConstants.APPS.ID, app.getPackageName());
                    values.put(DbConstants.APPS.NAME, app.getAppName());
                    values.put(DbConstants.APPS.SOURCE_CODE, app.getSourceCode());
                    db.insert(DATABASE_TABLE_APPS, null, values);
                }
            }
        }
    }

    public void updateApp(String id, Metadata metadata) {
        try (Cursor cursor = db.query(DATABASE_TABLE_APPS, null, DbConstants.APPS.ID + "=?",
                new String[]{id}, null, null, null)) {
            var values = new ContentValues();
            if (cursor.moveToFirst()) {
                values.put(DbConstants.APPS.NAME, metadata.getAppName());
                if (metadata.getSourceCode() != null) {
                    values.put(DbConstants.APPS.SOURCE_CODE, metadata.getSourceCode());
                }
                db.update(DATABASE_TABLE_APPS, values, DbConstants.APPS.ID + " = ?", new String[]{id});
            } else {
                values.put(DbConstants.APPS.ID, id);
                values.put(DbConstants.APPS.NAME, metadata.getAppName());
                values.put(DbConstants.APPS.SOURCE_CODE, metadata.getSourceCode());
                db.insert(DATABASE_TABLE_APPS, null, values);
            }
        }
        metadata.getBuilds().forEach(build -> upsertVersion(id, build.getVersionCode(), build.getVersionName()));
    }

    private void upsertVersion(String id, String versionCode, String versionName) {
        try (Cursor cursor = db.query(DATABASE_TABLE_VERSIONS, null,
                DbConstants.BUILDS.ID + " = ? AND " + DbConstants.BUILDS.VERSION_CODE + " = ?",
                new String[]{id, versionCode}, null, null, null)) {
            var values = new ContentValues();
            if (cursor.moveToFirst()) {
                values.put(DbConstants.VERSIONS.VERSION_NAME, versionName);
                db.update(DATABASE_TABLE_VERSIONS, values, DbConstants.BUILDS.ID + " = ? AND " + DbConstants.BUILDS.VERSION_CODE + " = ?", new String[]{id, versionCode});
            } else {
                values.put(DbConstants.VERSIONS.ID, id);
                values.put(DbConstants.VERSIONS.VERSION_CODE, versionCode);
                values.put(DbConstants.VERSIONS.VERSION_NAME, versionName);
                db.insert(DATABASE_TABLE_VERSIONS, null, values);
            }
        }
    }

    public void saveBuildRun(FdroidBuildRun buildRun, BuildRunType buildRunType) {
        Log.i(TAG, "Save new buildRun " + buildRunType + " " + buildRun.getLastModified());
        db.beginTransaction();

        db.delete(DATABASE_TABLE_BUILD_RUNS, DbConstants.BUILD_RUNS.BUILD_RUN_TYPE + " = ?", new String[]{buildRunType.name()});
        var valuesBuildRun = new ContentValues();
        valuesBuildRun.put(DbConstants.BUILD_RUNS.BUILD_RUN_TYPE, buildRunType.name());
        valuesBuildRun.put(DbConstants.BUILD_RUNS.START, buildRun.getStartTimestamp());
        valuesBuildRun.put(DbConstants.BUILD_RUNS.END, buildRun.getEndTimestamp());
        valuesBuildRun.put(DbConstants.BUILD_RUNS.LAST_MODIFIED, buildRun.getLastModified().getTime());
        valuesBuildRun.put(DbConstants.BUILD_RUNS.LAST_UPDATED, System.currentTimeMillis());
        valuesBuildRun.put(DbConstants.BUILD_RUNS.MAX_BUILD_TIME_REACHED, buildRun.isMaxBuildTimeReached() ? 1 : 0);
        valuesBuildRun.put(DbConstants.BUILD_RUNS.SUBCOMMAND, buildRun.getSubcommand());
        valuesBuildRun.put(DbConstants.BUILD_RUNS.DATA_COMMIT_ID, buildRun.getFdroiddata().getCommitId());
        db.insert(DATABASE_TABLE_BUILD_RUNS, null, valuesBuildRun);

        db.delete(DATABASE_TABLE_BUILDS, DbConstants.BUILDS.BUILD_RUN_TYPE + " = ?", new String[]{buildRunType.name()});
        Set<BuildItem> mergedBuildItems = new HashSet<>(buildRun.getFailedBuildItems());
        mergedBuildItems.addAll(buildRun.getSuccessfulBuildIds()); // add successful builds if not already contained with same versionCode
        for (BuildItem item : mergedBuildItems) {
            if (item.getId() == null) {
                continue;
            }
            var valuesBuild = new ContentValues();
            valuesBuild.put(DbConstants.BUILDS.BUILD_RUN_TYPE, buildRunType.name());
            valuesBuild.put(DbConstants.BUILDS.ID, item.getId());
            valuesBuild.put(DbConstants.BUILDS.VERSION_CODE, item.getCurrentVersionCode());
            valuesBuild.put(DbConstants.BUILDS.STATUS, item.getStatus().name());

            if (item.getStatus() == BuildStatus.SUCCESS) {
                for (BuildItem successItem : buildRun.getSuccessfulBuilds()) {
                    if (successItem.equals(item)) {
                        item = successItem; // overwrite item with details from SuccessfulBuilds
                    }
                }
            }
            valuesBuild.put(DbConstants.BUILDS.METADATA_PATH, item.getMetadatapath());
            db.insert(DATABASE_TABLE_BUILDS, null, valuesBuild);

            var versionName = item.getCurrentVersion();
            if (versionName == null) {
                versionName = buildRun.findVersionNameFor(item.getId(), item.getCurrentVersionCode());
            }
            if (versionName != null) {
                upsertVersion(item.getId(), item.getCurrentVersionCode(), versionName);
            }
        }

        updateApps(buildRun.getSuccessfulBuilds());

        db.setTransactionSuccessful();
        db.endTransaction();
    }

    @NonNull
    public Map<BuildRunType, BuildRun> loadBuildRuns(Set<BuildRunType> buildRunTypes) {
        var buildRuns = new HashMap<BuildRunType, BuildRun>();
        if (buildRunTypes.isEmpty()) {
            return buildRuns;
        }

        try (Cursor cursorBuildRuns = db.rawQuery("SELECT * FROM " + DATABASE_TABLE_BUILD_RUNS + " WHERE " + DbConstants.BUILD_RUNS.BUILD_RUN_TYPE + " IN (" + makePlaceholders(buildRunTypes.size()) + ")", toArray(buildRunTypes))) {
            while (cursorBuildRuns.moveToNext()) {
                var buildRun = createBuildRunFromCursor(cursorBuildRuns);
                buildRuns.put(buildRun.getBuildRunType(), buildRun);
                try (Cursor cursorBuildCount = db.rawQuery("SELECT " + DbConstants.BUILDS.STATUS + ", count(*) AS " + DbConstants.COUNTER + " FROM " + DATABASE_TABLE_BUILDS + " WHERE " + DbConstants.BUILDS.BUILD_RUN_TYPE + " = ? GROUP BY " + DbConstants.BUILDS.STATUS, new String[]{buildRun.getBuildRunType().name()})) {
                    while (cursorBuildCount.moveToNext()) {
                        int count = cursorBuildCount.getInt(cursorBuildCount.getColumnIndexOrThrow(DbConstants.COUNTER));
                        switch (BuildStatus.valueOf(cursorBuildCount.getString(cursorBuildCount.getColumnIndexOrThrow(DbConstants.BUILDS.STATUS)))) {
                            case SUCCESS:
                                buildRun.setSuccessCount(count);
                                break;
                            case FAILED:
                                buildRun.setFailedCount(count);
                                break;
                        }
                    }
                }
            }
        }
        return buildRuns;
    }

    public List<de.storchp.fdroidbuildstatus.model.App> loadAppBuilds(Set<BuildRunType> buildRunTypes, boolean includeFavorites, boolean includeSuccessful, boolean includeFailed) {
        Map<String, de.storchp.fdroidbuildstatus.model.App> favourites = includeFavorites ? getFavourites() : Collections.emptyMap();
        var apps = new ArrayList<de.storchp.fdroidbuildstatus.model.App>();
        if (!buildRunTypes.isEmpty()) {
            try (Cursor cursor = db.rawQuery("SELECT b." + DbConstants.BUILDS.BUILD_RUN_TYPE
                    + ", b." + DbConstants.BUILDS.ID
                    + ", b." + DbConstants.BUILDS.STATUS
                    + ", v." + DbConstants.VERSIONS.VERSION_NAME
                    + ", b." + DbConstants.BUILDS.VERSION_CODE
                    + ", b." + DbConstants.BUILDS.METADATA_PATH
                    + ", a." + DbConstants.APPS.SOURCE_CODE
                    + ", a." + DbConstants.APPS.NAME
                    + ", a." + DbConstants.APPS.FAVOURITE
                    + ", r." + DbConstants.BUILD_RUNS.DATA_COMMIT_ID
                    + ", a." + DbConstants.APPS.DISABLED
                    + ", a." + DbConstants.APPS.NEEDS_UPDATE
                    + " FROM " + DATABASE_TABLE_BUILDS + " b "
                    + " LEFT JOIN " + DATABASE_TABLE_VERSIONS + " v ON b." + DbConstants.BUILDS.ID + " = v." + DbConstants.VERSIONS.ID + " AND b." + DbConstants.BUILDS.VERSION_CODE + " = v." + DbConstants.VERSIONS.VERSION_CODE
                    + " LEFT JOIN " + DATABASE_TABLE_APPS + " a ON b." + DbConstants.BUILDS.ID + " = a." + DbConstants.APPS.ID
                    + " LEFT JOIN " + DATABASE_TABLE_BUILD_RUNS + " r ON r." + DbConstants.BUILD_RUNS.BUILD_RUN_TYPE + " = b." + DbConstants.BUILD_RUNS.BUILD_RUN_TYPE
                    + " WHERE b." + DbConstants.BUILDS.BUILD_RUN_TYPE + " IN (" + makePlaceholders(buildRunTypes.size()) + ")"
                    + " ORDER BY b." + DbConstants.BUILDS.ID, toArray(buildRunTypes))) {
                de.storchp.fdroidbuildstatus.model.App app = null;
                while (cursor.moveToNext()) {
                    var id = cursor.getString(cursor.getColumnIndexOrThrow(DbConstants.BUILDS.ID));
                    if (app == null || !app.getId().equals(id)) {
                        app = de.storchp.fdroidbuildstatus.model.App.builder()
                                .id(id)
                                .name(cursor.getString(cursor.getColumnIndexOrThrow(DbConstants.APPS.NAME)))
                                .favourite(cursor.getInt(cursor.getColumnIndexOrThrow(DbConstants.APPS.FAVOURITE)) == 1)
                                .disabled(cursor.getInt(cursor.getColumnIndexOrThrow(DbConstants.APPS.DISABLED)) == 1)
                                .needsUpdate(cursor.getInt(cursor.getColumnIndexOrThrow(DbConstants.APPS.NEEDS_UPDATE)) == 1)
                                .sourceCode(cursor.getString(cursor.getColumnIndexOrThrow(DbConstants.APPS.SOURCE_CODE)))
                                .build();
                    }
                    var appBuild = createAppBuildFromCursor(cursor);
                    if ((includeSuccessful && appBuild.getStatus() == BuildStatus.SUCCESS)
                            || (includeFailed && appBuild.getStatus() == BuildStatus.FAILED)) {
                        app.getAppBuilds().add(appBuild);
                        if (!includeFavorites || app.isFavourite()) {
                            if (!apps.contains(app)) {
                                apps.add(app);
                                favourites.remove(id);
                            }
                        }
                    }
                }
            }
        }

        // include rest of the favorites if no other filter is set
        if (includeSuccessful && includeFailed && buildRunTypes.size() > 1) {
            apps.addAll(favourites.values());
        }

        return apps;
    }

    public de.storchp.fdroidbuildstatus.model.App loadAppBuilds(String id, Set<BuildRunType> buildRunTypes) {
        if (id == null) {
            return null;
        }
        de.storchp.fdroidbuildstatus.model.App app = null;
        var selectionArgs = new ArrayList<String>();
        selectionArgs.add(id);
        selectionArgs.addAll(Arrays.asList(toArray(buildRunTypes)));

        try (Cursor cursor = db.rawQuery("SELECT b." + DbConstants.BUILDS.BUILD_RUN_TYPE
                        + ", b." + DbConstants.BUILDS.ID
                        + ", b." + DbConstants.BUILDS.STATUS
                        + ", v." + DbConstants.VERSIONS.VERSION_NAME
                        + ", b." + DbConstants.BUILDS.VERSION_CODE
                        + ", b." + DbConstants.BUILDS.METADATA_PATH
                        + ", a." + DbConstants.APPS.SOURCE_CODE
                        + ", a." + DbConstants.APPS.NAME
                        + ", a." + DbConstants.APPS.FAVOURITE
                        + ", r." + DbConstants.BUILD_RUNS.DATA_COMMIT_ID
                        + ", a." + DbConstants.APPS.DISABLED
                        + ", a." + DbConstants.APPS.NEEDS_UPDATE
                        + " FROM " + DATABASE_TABLE_BUILDS + " b "
                        + " LEFT JOIN " + DATABASE_TABLE_VERSIONS + " v ON b." + DbConstants.BUILDS.ID + " = v." + DbConstants.VERSIONS.ID + " AND b." + DbConstants.BUILDS.VERSION_CODE + " = v." + DbConstants.VERSIONS.VERSION_CODE
                        + " LEFT JOIN " + DATABASE_TABLE_APPS + " a ON b." + DbConstants.BUILDS.ID + " = a." + DbConstants.APPS.ID
                        + " LEFT JOIN " + DATABASE_TABLE_BUILD_RUNS + " r ON r." + DbConstants.BUILD_RUNS.BUILD_RUN_TYPE + " = b." + DbConstants.BUILD_RUNS.BUILD_RUN_TYPE
                        + " WHERE b." + DbConstants.BUILDS.ID + " = ? AND b." + DbConstants.BUILDS.BUILD_RUN_TYPE + " IN (" + makePlaceholders(buildRunTypes.size()) + ")"
                , selectionArgs.toArray(new String[0]))) {
            while (cursor.moveToNext()) {
                if (app == null) {
                    app = de.storchp.fdroidbuildstatus.model.App.builder()
                            .id(cursor.getString(cursor.getColumnIndexOrThrow(DbConstants.BUILDS.ID)))
                            .name(cursor.getString(cursor.getColumnIndexOrThrow(DbConstants.APPS.NAME)))
                            .favourite(cursor.getInt(cursor.getColumnIndexOrThrow(DbConstants.APPS.FAVOURITE)) == 1)
                            .disabled(cursor.getInt(cursor.getColumnIndexOrThrow(DbConstants.APPS.DISABLED)) == 1)
                            .needsUpdate(cursor.getInt(cursor.getColumnIndexOrThrow(DbConstants.APPS.NEEDS_UPDATE)) == 1)
                            .sourceCode(cursor.getString(cursor.getColumnIndexOrThrow(DbConstants.APPS.SOURCE_CODE)))
                            .build();
                }

                app.getAppBuilds().add(createAppBuildFromCursor(cursor));
            }
        }
        return app;
    }

    private String[] toArray(Set<BuildRunType> buildRunTypes) {
        return buildRunTypes.stream()
                .map(BuildRunType::name)
                .toArray(String[]::new);
    }

    private String makePlaceholders(int len) {
        if (len < 1) {
            // It will lead to an invalid query anyway ..
            throw new RuntimeException("No placeholders");
        } else {
            return String.join(",", Collections.nCopies(len, "?"));
        }
    }

    @NonNull
    private AppBuild createAppBuildFromCursor(Cursor cursor) {
        return AppBuild.builder()
                .status(BuildStatus.valueOf(cursor.getString(cursor.getColumnIndexOrThrow(DbConstants.BUILDS.STATUS))))
                .buildRunType(BuildRunType.valueOf(cursor.getString(cursor.getColumnIndexOrThrow(DbConstants.BUILDS.BUILD_RUN_TYPE))))
                .versionName(cursor.getString(cursor.getColumnIndexOrThrow(DbConstants.VERSIONS.VERSION_NAME)))
                .versionCode(cursor.getString(cursor.getColumnIndexOrThrow(DbConstants.BUILDS.VERSION_CODE)))
                .metadatapath(cursor.getString(cursor.getColumnIndexOrThrow(DbConstants.BUILDS.METADATA_PATH)))
                .dataCommitId(cursor.getString(cursor.getColumnIndexOrThrow(DbConstants.BUILD_RUNS.DATA_COMMIT_ID)))
                .build();
    }

    @NonNull
    private BuildRun createBuildRunFromCursor(Cursor cursor) {
        var buildRun = new BuildRun();
        buildRun.setBuildRunType(BuildRunType.valueOf(cursor.getString(cursor.getColumnIndexOrThrow(DbConstants.BUILD_RUNS.BUILD_RUN_TYPE))));
        buildRun.setStartTimestamp(cursor.getLong(cursor.getColumnIndexOrThrow(DbConstants.BUILD_RUNS.START)));
        buildRun.setEndTimestamp(cursor.getLong(cursor.getColumnIndexOrThrow(DbConstants.BUILD_RUNS.END)));
        buildRun.setLastModified(new Date(cursor.getLong(cursor.getColumnIndexOrThrow(DbConstants.BUILD_RUNS.LAST_MODIFIED))));
        buildRun.setLastUpdated(new Date(cursor.getLong(cursor.getColumnIndexOrThrow(DbConstants.BUILD_RUNS.LAST_UPDATED))));
        buildRun.setMaxBuildTimeReached(cursor.getInt(cursor.getColumnIndexOrThrow(DbConstants.BUILD_RUNS.MAX_BUILD_TIME_REACHED)) == 1);
        buildRun.setSubcommand(cursor.getString(cursor.getColumnIndexOrThrow(DbConstants.BUILD_RUNS.SUBCOMMAND)));
        return buildRun;
    }

    public void updateBuildLog(String id, String versionCode, BuildRunType buildRunType, String log) {
        var values = new ContentValues();
        values.put(DbConstants.BUILDS.LOG, log);
        db.update(DATABASE_TABLE_BUILDS, values,
                DbConstants.BUILDS.ID + " = ? AND " + DbConstants.BUILDS.VERSION_CODE + " = ? AND " + DbConstants.BUILDS.BUILD_RUN_TYPE + " = ?",
                new String[]{id, versionCode, buildRunType.name()});
    }

    public void saveUpdate(Update update) {
        Log.i(TAG, "Save new update disabled = " + update.getDisabled().size() + ", needs update = " + update.getNeedsUpdate().size());
        db.beginTransaction();

        var valuesDis = new ContentValues();
        valuesDis.put(DbConstants.APPS.DISABLED, false);
        db.update(DATABASE_TABLE_APPS, valuesDis, null, null);

        valuesDis.put(DbConstants.APPS.DISABLED, true);
        for (String disabledId : update.getDisabled()) {
            int updated = db.update(DATABASE_TABLE_APPS, valuesDis, DbConstants.APPS.ID + " = ?", new String[]{disabledId});
            if (updated == 0) {
                var values = new ContentValues();
                values.put(DbConstants.APPS.ID, disabledId);
                values.put(DbConstants.APPS.DISABLED, true);
                db.insert(DATABASE_TABLE_APPS, null, values);
            }
        }

        var valuesUpd = new ContentValues();
        valuesUpd.put(DbConstants.APPS.NEEDS_UPDATE, false);
        db.update(DATABASE_TABLE_APPS, valuesUpd, null, null);

        valuesUpd.put(DbConstants.APPS.NEEDS_UPDATE, true);
        for (String needsUpdateId : update.getNeedsUpdate()) {
            int updated = db.update(DATABASE_TABLE_APPS, valuesUpd, DbConstants.APPS.ID + " = ?", new String[]{needsUpdateId});
            if (updated == 0) {
                var values = new ContentValues();
                values.put(DbConstants.APPS.ID, needsUpdateId);
                values.put(DbConstants.APPS.NEEDS_UPDATE, true);
                db.insert(DATABASE_TABLE_APPS, null, values);
            }
        }

        db.setTransactionSuccessful();
        db.endTransaction();
    }

    public String getBuildLog(String id, String versionCode, BuildRunType buildRunType) {
        try (Cursor cursor = db.query(DATABASE_TABLE_BUILDS,
                new String[]{DbConstants.BUILDS.LOG}, DbConstants.BUILDS.ID + " = ? AND " + DbConstants.BUILDS.VERSION_CODE + " = ? AND " + DbConstants.BUILDS.BUILD_RUN_TYPE + " = ?",
                new String[]{id, versionCode, buildRunType.name()}, null, null, null)) {
            if (cursor.moveToFirst()) {
                return cursor.getString(cursor.getColumnIndexOrThrow(DbConstants.BUILDS.LOG));
            }
        }

        return null;
    }

    public de.storchp.fdroidbuildstatus.model.App loadApp(String id) {
        if (id == null) {
            return null;
        }
        try (Cursor cursor = db.rawQuery("SELECT * FROM " + DATABASE_TABLE_APPS + " WHERE " + DbConstants.APPS.ID + " = ?", new String[]{id})) {
            if (cursor.moveToFirst()) {
                return createAppFromCursor(cursor);
            }
        }
        return null;
    }

    public Set<AppNotification> getNotificationsFor(BuildRunType buildRunType, long startTimestamp) {
        var notifiedApps = new HashSet<AppNotification>();
        try (Cursor cursor = db.query(DATABASE_TABLE_NOTIFICATIONS, new String[]{DbConstants.NOTIFICATIONS.ID, DbConstants.NOTIFICATIONS.VERSION_CODE},
                DbConstants.NOTIFICATIONS.BUILD_RUN_TYPE + " = ? AND " + DbConstants.NOTIFICATIONS.START + " = ?",
                new String[]{buildRunType.name(), String.valueOf(startTimestamp)}, null, null, null)) {
            while (cursor.moveToNext()) {
                notifiedApps.add(AppNotification.builder()
                        .id(cursor.getString(cursor.getColumnIndexOrThrow(DbConstants.NOTIFICATIONS.ID)))
                        .versionCode(cursor.getString(cursor.getColumnIndexOrThrow(DbConstants.NOTIFICATIONS.VERSION_CODE)))
                        .build());
            }
        }

        return notifiedApps;
    }

    public void saveNotifications(BuildRunType buildRunType, long startTimestamp, Set<AppNotification> notifiedApps) {
        db.beginTransaction();

        db.delete(DATABASE_TABLE_NOTIFICATIONS, DbConstants.NOTIFICATIONS.BUILD_RUN_TYPE + " = ?", new String[]{buildRunType.name()});
        for (AppNotification appNotification : notifiedApps) {
            var values = new ContentValues();
            values.put(DbConstants.NOTIFICATIONS.BUILD_RUN_TYPE, buildRunType.name());
            values.put(DbConstants.NOTIFICATIONS.START, startTimestamp);
            values.put(DbConstants.NOTIFICATIONS.ID, appNotification.getId());
            values.put(DbConstants.NOTIFICATIONS.VERSION_CODE, appNotification.getVersionCode());
            db.insert(DATABASE_TABLE_NOTIFICATIONS, null, values);
        }

        db.setTransactionSuccessful();
        db.endTransaction();
    }

    public List<App> findApps(String search) {
        if (search == null) {
            return null;
        }
        var apps = new ArrayList<App>();
        try (Cursor cursor = db.rawQuery("SELECT * FROM " + DATABASE_TABLE_APPS + " WHERE " + DbConstants.APPS.ID + " = ? OR " + DbConstants.APPS.NAME + " LIKE ?", new String[]{search, search + "%"})) {
            while (cursor.moveToNext()) {
                apps.add(createAppFromCursor(cursor));
            }
        }
        return apps;
    }

}

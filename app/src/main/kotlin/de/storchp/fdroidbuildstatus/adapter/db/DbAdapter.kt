package de.storchp.fdroidbuildstatus.adapter.db

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import de.storchp.fdroidbuildstatus.adapter.db.DbConstants.Apps
import de.storchp.fdroidbuildstatus.adapter.db.DbConstants.BuildRuns
import de.storchp.fdroidbuildstatus.adapter.db.DbConstants.Builds
import de.storchp.fdroidbuildstatus.adapter.db.DbConstants.Companion.DATABASE_TABLE_APPS
import de.storchp.fdroidbuildstatus.adapter.db.DbConstants.Companion.DATABASE_TABLE_BUILDS
import de.storchp.fdroidbuildstatus.adapter.db.DbConstants.Companion.DATABASE_TABLE_BUILD_RUNS
import de.storchp.fdroidbuildstatus.adapter.db.DbConstants.Companion.DATABASE_TABLE_VERSIONS
import de.storchp.fdroidbuildstatus.adapter.db.DbConstants.Notifications
import de.storchp.fdroidbuildstatus.adapter.db.DbConstants.Versions
import de.storchp.fdroidbuildstatus.adapter.fdroid.Index
import de.storchp.fdroidbuildstatus.adapter.fdroid.RunningResult
import de.storchp.fdroidbuildstatus.adapter.fdroid.UpdateResult
import de.storchp.fdroidbuildstatus.adapter.gitlab.Metadata
import de.storchp.fdroidbuildstatus.model.App
import de.storchp.fdroidbuildstatus.model.AppBuild
import de.storchp.fdroidbuildstatus.model.AppNotification
import de.storchp.fdroidbuildstatus.model.BuildCycle
import de.storchp.fdroidbuildstatus.model.BuildRun
import de.storchp.fdroidbuildstatus.model.BuildStatus
import de.storchp.fdroidbuildstatus.model.StatusFilter
import okio.use
import java.util.Date


class DbAdapter(private val context: Context) {
    private lateinit var dbHelper: DbOpenHelper
    private lateinit var db: SQLiteDatabase
    fun open() {
        dbHelper = DbOpenHelper(context)
        db = dbHelper.writableDatabase
    }

    @Suppress("UNUSED")
    fun close() {
        db.close()
        dbHelper.close()
    }

    val favourites: Map<String, App>
        get() {
            val apps = mutableMapOf<String, App>()
            db.rawQuery(
                "SELECT * FROM " + DATABASE_TABLE_APPS + " WHERE " + Apps.FAVOURITE + " = 1",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val app = createAppFromCursor(cursor)
                    apps[app.id] = app
                }
            }
            return apps
        }

    private fun createAppFromCursor(cursor: Cursor): App {
        return App(
            cursor.getString(cursor.getColumnIndexOrThrow(Apps.ID)),
            cursor.getString(cursor.getColumnIndexOrThrow(Apps.NAME)),
            cursor.getInt(cursor.getColumnIndexOrThrow(Apps.FAVOURITE)) == 1,
            cursor.getString(cursor.getColumnIndexOrThrow(Apps.SOURCE_CODE)),
            cursor.getInt(cursor.getColumnIndexOrThrow(Apps.DISABLED)) == 1,
            cursor.getInt(cursor.getColumnIndexOrThrow(Apps.NEEDS_UPDATE)) == 1,
            cursor.getInt(cursor.getColumnIndexOrThrow(Apps.ARCHIVED)) == 1,
            cursor.getInt(cursor.getColumnIndexOrThrow(Apps.NO_PACKAGES)) == 1,
            cursor.getInt(cursor.getColumnIndexOrThrow(Apps.NO_UPDATE_CHECK)) == 1
        )
    }

    fun saveBuildRun(buildRun: RunningResult?, buildCycle: BuildCycle) {
        Log.i(TAG, "Save new buildRun " + buildCycle + " " + buildRun!!.lastModified)
        db.beginTransaction()
        db.delete(
            DATABASE_TABLE_BUILD_RUNS,
            BuildRuns.BUILD_RUN_TYPE + " = ?",
            arrayOf(buildCycle.name)
        )
        val valuesBuildRun = ContentValues()
        valuesBuildRun.put(BuildRuns.BUILD_RUN_TYPE, buildCycle.name)
        valuesBuildRun.put(BuildRuns.START, buildRun.startTimestamp)
        valuesBuildRun.put(BuildRuns.END, buildRun.endTimestamp)
        valuesBuildRun.put(
            BuildRuns.LAST_MODIFIED,
            if (buildRun.lastModified != null) buildRun.lastModified!!.time else null
        )
        valuesBuildRun.put(BuildRuns.LAST_UPDATED, System.currentTimeMillis())
        valuesBuildRun.put(
            BuildRuns.MAX_BUILD_TIME_REACHED,
            if (buildRun.getMaxBuildTimeReached()) 1 else 0
        )
        valuesBuildRun.put(BuildRuns.SUBCOMMAND, buildRun.subcommand)
        valuesBuildRun.put(BuildRuns.DATA_COMMIT_ID, buildRun.fdroiddata.commitId)
        db.insert(DATABASE_TABLE_BUILD_RUNS, null, valuesBuildRun)
        db.delete(
            DATABASE_TABLE_BUILDS,
            Builds.BUILD_RUN_TYPE + " = ?",
            arrayOf(buildCycle.name)
        )
        for (item in buildRun.getBuildItems()) {
            item!!.id
            val valuesBuild = ContentValues()
            valuesBuild.put(Builds.BUILD_RUN_TYPE, buildCycle.name)
            valuesBuild.put(Builds.ID, item.id)
            valuesBuild.put(Builds.VERSION_CODE, item.versionCode)
            valuesBuild.put(Builds.STATUS, item.status.name)
            db.insert(DATABASE_TABLE_BUILDS, null, valuesBuild)
            insertAppIfMissing(item.id)
        }
        db.setTransactionSuccessful()
        db.endTransaction()
    }

    private fun insertAppIfMissing(id: String) {
        val values = ContentValues()
        values.put(Apps.ID, id)
        db.insertWithOnConflict(DATABASE_TABLE_APPS, null, values, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun saveFavourite(id: String) {
        db.query(DATABASE_TABLE_APPS, null, Apps.ID + " = ?", arrayOf(id), null, null, null)
            .use { cursor ->
                val values = ContentValues()
                values.put(Apps.FAVOURITE, 1)
                if (cursor.moveToFirst()) {
                    db.update(
                        DATABASE_TABLE_APPS,
                        values,
                        Apps.ID + " = ?",
                        arrayOf(id)
                    )
                    return
                }
                values.put(Apps.ID, id)
                db.insert(DATABASE_TABLE_APPS, null, values)
            }
    }

    fun toggleFavourite(id: String) {
        db.query(DATABASE_TABLE_APPS, null, Apps.ID + " = ?", arrayOf(id), null, null, null)
            .use { cursor ->
                val values = ContentValues()
                if (cursor.moveToFirst()) {
                    val fav =
                        cursor.getInt(cursor.getColumnIndexOrThrow(Apps.FAVOURITE))
                    values.put(Apps.FAVOURITE, if (fav == 0) 1 else 0)
                    db.update(
                        DATABASE_TABLE_APPS,
                        values,
                        Apps.ID + " = ?",
                        arrayOf(id)
                    )
                    return
                }
                values.put(Apps.ID, id)
                values.put(Apps.FAVOURITE, 1)
                db.insert(DATABASE_TABLE_APPS, null, values)
            }
    }

    fun saveUpdate(updateResult: UpdateResult, running: Boolean) {
        Log.i(TAG, "Save new update " + updateResult.lastModified)
        db.beginTransaction()
        updateAppFeature(Apps.DISABLED, running, updateResult.disabled)
        updateAppFeature(Apps.NEEDS_UPDATE, running, updateResult.needsUpdate)
        updateAppFeature(Apps.ARCHIVED, running, updateResult.archivePolicy0)
        updateAppFeature(Apps.NO_PACKAGES, running, updateResult.noPackages)
        updateAppFeature(Apps.NO_UPDATE_CHECK, running, updateResult.noUpdateCheck)
        saveBuildRun(updateResult, if (running) BuildCycle.RUNNING else BuildCycle.UPDATE)
        db.setTransactionSuccessful()
        db.endTransaction()
    }

    private fun updateAppFeature(column: String, running: Boolean, appIds: Set<String>) {
        val updateValues = ContentValues()
        updateValues.put(column, false)
        if (!running) {
            db.update(DATABASE_TABLE_APPS, updateValues, null, null)
        }
        updateValues.put(column, true)
        for (id in appIds) {
            val updated =
                db.update(DATABASE_TABLE_APPS, updateValues, Apps.ID + " = ?", arrayOf(id))
            if (updated == 0) {
                val insertValues = ContentValues()
                insertValues.put(Apps.ID, id)
                insertValues.put(column, true)
                db.insert(DATABASE_TABLE_APPS, null, insertValues)
            }
        }
    }

    fun updateApps(apps: Collection<Index.App>) {
        for (app in apps) {
            db.query(
                DATABASE_TABLE_APPS,
                null,
                Apps.ID + "=?",
                arrayOf(app.packageName.toString()),
                null,
                null,
                null
            ).use { cursor ->
                val values = ContentValues()
                if (cursor.moveToFirst()) {
                    values.put(Apps.NAME, app.appName)
                    if (app.sourceCode != null) {
                        values.put(Apps.SOURCE_CODE, app.sourceCode)
                    }
                    db.update(
                        DATABASE_TABLE_APPS,
                        values,
                        Apps.ID + " = ?",
                        arrayOf(app.packageName)
                    )
                } else {
                    values.put(Apps.ID, app.packageName)
                    values.put(Apps.NAME, app.appName)
                    values.put(Apps.SOURCE_CODE, app.sourceCode)
                    db.insert(DATABASE_TABLE_APPS, null, values)
                }
            }
        }
    }

    fun loadBuildRuns(): Map<BuildCycle, BuildRun> {
        val buildRuns = HashMap<BuildCycle, BuildRun>()
        db.rawQuery(
            "SELECT * FROM $DATABASE_TABLE_BUILD_RUNS",
            arrayOf<String>()
        ).use { cursorBuildRuns ->
            while (cursorBuildRuns.moveToNext()) {
                val buildRun = createBuildRunFromCursor(cursorBuildRuns)
                if (buildRun != null) {
                    buildRuns[buildRun.buildCycle] = buildRun
                    db.rawQuery(
                        "SELECT " + Builds.STATUS + ", COUNT(*) AS " + DbConstants.COUNTER + " FROM " + DATABASE_TABLE_BUILDS + " WHERE " + Builds.BUILD_RUN_TYPE + " = ? GROUP BY " + Builds.STATUS,
                        arrayOf(buildRun.buildCycle.name)
                    ).use { cursorBuildCount ->
                        while (cursorBuildCount.moveToNext()) {
                            val count = cursorBuildCount.getInt(
                                cursorBuildCount.getColumnIndexOrThrow(DbConstants.COUNTER)
                            )
                            when (BuildStatus.valueOf(
                                cursorBuildCount.getString(
                                    cursorBuildCount.getColumnIndexOrThrow(
                                        Builds.STATUS
                                    )
                                )
                            )) {
                                BuildStatus.SUCCESS -> buildRun.successCount = count
                                BuildStatus.MISSING, BuildStatus.FAILED -> buildRun.failedCount =
                                    count
                            }
                        }
                    }
                }
            }
        }
        return buildRuns
    }

    fun loadApp(id: String): App? {
        db.rawQuery(
            "SELECT * FROM $DATABASE_TABLE_APPS" + " WHERE " + Apps.ID + " = ?",
            arrayOf(id)
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return createAppFromCursor(cursor)
            }
        }
        return null
    }

    fun updateApp(id: String, metadata: Metadata) {
        db.query(DATABASE_TABLE_APPS, null, Apps.ID + "=?", arrayOf(id), null, null, null)
            .use { cursor ->
                val values = ContentValues()
                if (cursor.moveToFirst()) {
                    values.put(Apps.NAME, metadata.appName)
                    metadata.sourceCode?.let {
                        values.put(Apps.SOURCE_CODE, it)
                    }
                    db.update(
                        DATABASE_TABLE_APPS,
                        values,
                        Apps.ID + " = ?",
                        arrayOf(id)
                    )
                } else {
                    values.put(Apps.ID, id)
                    values.put(Apps.NAME, metadata.appName)
                    values.put(Apps.SOURCE_CODE, metadata.sourceCode)
                    db.insert(DATABASE_TABLE_APPS, null, values)
                }
            }
        metadata.builds.forEach { build ->
            upsertVersion(
                id,
                build.versionCode,
                build.versionName,
            )
        }
    }

    private fun upsertVersion(id: String, versionCode: String, versionName: String?) {
        db.query(
            DATABASE_TABLE_VERSIONS,
            null,
            Builds.ID + " = ? AND " + Builds.VERSION_CODE + " = ?",
            arrayOf(id, versionCode),
            null,
            null,
            null
        ).use { cursor ->
            val values = ContentValues()
            if (cursor.moveToFirst()) {
                values.put(Versions.VERSION_NAME, versionName)
                db.update(
                    DATABASE_TABLE_VERSIONS,
                    values,
                    Builds.ID + " = ? AND " + Builds.VERSION_CODE + " = ?",
                    arrayOf(id, versionCode)
                )
            } else {
                values.put(Versions.ID, id)
                values.put(Versions.VERSION_CODE, versionCode)
                values.put(Versions.VERSION_NAME, versionName)
                db.insert(DATABASE_TABLE_VERSIONS, null, values)
            }
        }
    }

    fun loadAppBuilds(id: String): App? {
        var app: App? = null
        val selectionArgs = ArrayList<String>()
        selectionArgs.add(id)
        db.rawQuery(
            (((("SELECT b." + Builds.BUILD_RUN_TYPE
                    + ", b." + Builds.ID
                    + ", b." + Builds.STATUS
                    + ", v." + Versions.VERSION_NAME
                    + ", b." + Builds.VERSION_CODE
                    + ", a." + Apps.SOURCE_CODE
                    + ", a." + Apps.NAME
                    + ", a." + Apps.FAVOURITE
                    + ", r." + BuildRuns.DATA_COMMIT_ID
                    + ", a." + Apps.DISABLED
                    + ", a." + Apps.NEEDS_UPDATE
                    + ", a." + Apps.ARCHIVED
                    + ", a." + Apps.NO_PACKAGES
                    + ", a." + Apps.NO_UPDATE_CHECK
                    + " FROM " + DATABASE_TABLE_APPS) + " a "
                    + " LEFT JOIN " + DATABASE_TABLE_BUILDS) + " b ON b." + Builds.ID + " = a." + Apps.ID
                    + " LEFT JOIN " + DATABASE_TABLE_VERSIONS) + " v ON b." + Builds.ID + " = v." + Versions.ID + " AND b." + Builds.VERSION_CODE + " = v." + Versions.VERSION_CODE
                    + " LEFT JOIN " + DATABASE_TABLE_BUILD_RUNS) + " r ON r." + BuildRuns.BUILD_RUN_TYPE + " = b." + BuildRuns.BUILD_RUN_TYPE
                    + " WHERE b." + Builds.ID + " = ?", selectionArgs.toTypedArray()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                if (app == null) {
                    app = App(
                        cursor.getString(cursor.getColumnIndexOrThrow(Builds.ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(Apps.NAME)),
                        cursor.getInt(cursor.getColumnIndexOrThrow(Apps.FAVOURITE)) == 1,
                        cursor.getString(cursor.getColumnIndexOrThrow(Apps.SOURCE_CODE)),
                        cursor.getInt(cursor.getColumnIndexOrThrow(Apps.DISABLED)) == 1,
                        cursor.getInt(cursor.getColumnIndexOrThrow(Apps.NEEDS_UPDATE)) == 1,
                        cursor.getInt(cursor.getColumnIndexOrThrow(Apps.ARCHIVED)) == 1,
                        cursor.getInt(cursor.getColumnIndexOrThrow(Apps.NO_PACKAGES)) == 1,
                        cursor.getInt(cursor.getColumnIndexOrThrow(Apps.NO_UPDATE_CHECK)) == 1
                    )
                }
                val appBuild = createAppBuildFromCursor(cursor)
                if (appBuild != null) {
                    app!!.appBuilds.add(appBuild)
                }
            }
        }
        return app
    }

    fun loadAppBuilds(
        buildCycle: BuildCycle,
        includeFavorites: Boolean,
        statusFilter: StatusFilter,
    ): List<App> {
        val favourites: MutableMap<String, App> =
            if (includeFavorites) favourites.toMutableMap() else mutableMapOf()
        var appFilter = ""
        if (statusFilter === StatusFilter.DISABLED) {
            appFilter = " AND a." + Apps.DISABLED + " = 1"
        } else if (statusFilter === StatusFilter.ARCHIVED) {
            appFilter = " AND a." + Apps.ARCHIVED + " = 1"
        } else if (statusFilter === StatusFilter.NEEDS_UPDATE) {
            appFilter = " AND a." + Apps.NEEDS_UPDATE + " = 1"
        } else if (statusFilter === StatusFilter.NO_PACKAGES) {
            appFilter = " AND a." + Apps.NO_PACKAGES + " = 1"
        } else if (statusFilter === StatusFilter.NO_UPDATE_CHECK) {
            appFilter = " AND a." + Apps.NO_UPDATE_CHECK + " = 1"
        }
        var buildRunTypeFilter = ""
        if (buildCycle === BuildCycle.UPDATE) {
            buildRunTypeFilter =
                " AND ( b." + Builds.BUILD_RUN_TYPE + " = '" + buildCycle.name + "'"
            buildRunTypeFilter += " OR  a." + Apps.DISABLED + " = 1"
            buildRunTypeFilter += " OR  a." + Apps.ARCHIVED + " = 1"
            buildRunTypeFilter += " OR  a." + Apps.NEEDS_UPDATE + " = 1"
            buildRunTypeFilter += " OR  a." + Apps.NO_PACKAGES + " = 1"
            buildRunTypeFilter += " OR  a." + Apps.NO_UPDATE_CHECK + " = 1 )"
        } else if (buildCycle.isAppBuildFilter) {
            buildRunTypeFilter =
                " AND b." + Builds.BUILD_RUN_TYPE + " = '" + buildCycle.name + "'"
        }
        var favFilter = ""
        if (includeFavorites) {
            favFilter = " AND a." + Apps.FAVOURITE + " = 1"
        }

        val apps = buildList {
            db.rawQuery(
                "SELECT b." + Builds.BUILD_RUN_TYPE
                        + ", a." + Apps.ID
                        + ", b." + Builds.STATUS
                        + ", v." + Versions.VERSION_NAME
                        + ", b." + Builds.VERSION_CODE
                        + ", a." + Apps.SOURCE_CODE
                        + ", a." + Apps.NAME
                        + ", a." + Apps.FAVOURITE
                        + ", r." + BuildRuns.DATA_COMMIT_ID
                        + ", a." + Apps.DISABLED
                        + ", a." + Apps.NEEDS_UPDATE
                        + ", a." + Apps.ARCHIVED
                        + ", a." + Apps.NO_PACKAGES
                        + ", a." + Apps.NO_UPDATE_CHECK
                        + " FROM " + DATABASE_TABLE_APPS + " a "
                        + " LEFT JOIN " + DATABASE_TABLE_BUILDS + " b ON b." + Builds.ID + " = a." + Apps.ID
                        + " LEFT JOIN " + DATABASE_TABLE_VERSIONS + " v ON b." + Builds.ID + " = v." + Versions.ID + " AND b." + Builds.VERSION_CODE + " = v." + Versions.VERSION_CODE
                        + " LEFT JOIN " + DATABASE_TABLE_BUILD_RUNS + " r ON r." + BuildRuns.BUILD_RUN_TYPE + " = b." + BuildRuns.BUILD_RUN_TYPE
                        + " WHERE 1 = 1 "
                        + buildRunTypeFilter
                        + appFilter
                        + favFilter
                        + " ORDER BY b." + Builds.ID, arrayOf<String>()
            ).use { cursor ->
                var app: App? = null
                while (cursor.moveToNext()) {
                    val id = cursor.getString(cursor.getColumnIndexOrThrow(Apps.ID))
                    if (app == null || app.id != id) {
                        app = App(
                            id = id,
                            name = cursor.getString(cursor.getColumnIndexOrThrow(Apps.NAME)),
                            favourite = cursor.getInt(cursor.getColumnIndexOrThrow(Apps.FAVOURITE)) == 1,
                            sourceCode = cursor.getString(cursor.getColumnIndexOrThrow(Apps.SOURCE_CODE)),
                            disabled = cursor.getInt(cursor.getColumnIndexOrThrow(Apps.DISABLED)) == 1,
                            needsUpdate = cursor.getInt(cursor.getColumnIndexOrThrow(Apps.NEEDS_UPDATE)) == 1,
                            archived = cursor.getInt(cursor.getColumnIndexOrThrow(Apps.ARCHIVED)) == 1,
                            noPackages = cursor.getInt(cursor.getColumnIndexOrThrow(Apps.NO_PACKAGES)) == 1,
                            noUpdateCheck = cursor.getInt(cursor.getColumnIndexOrThrow(Apps.NO_UPDATE_CHECK)) == 1
                        )
                    }
                    val appBuild = createAppBuildFromCursor(cursor)
                    if (appBuild != null && (!statusFilter.isBuildFilter || statusFilter === StatusFilter.SUCCESSFUL_BUILD && appBuild.status === BuildStatus.SUCCESS || statusFilter === StatusFilter.FAILED_BUILD && appBuild.status === BuildStatus.FAILED || statusFilter === StatusFilter.MISSING_BUILD && appBuild.status === BuildStatus.MISSING)) {
                        app.appBuilds.add(appBuild)
                    }
                    if (contains(app)) {
                        continue
                    }
                    if (statusFilter.isBuildFilter && app.appBuilds.isEmpty()) {
                        continue
                    }
                    if (!statusFilter.isAppFilter && app.appBuilds.isEmpty() && !includeFavorites && buildCycle != BuildCycle.NONE && app.hasNoBuildStatusProperties()) {
                        continue
                    }
                    add(app)
                    favourites.remove(app.id)
                }
            }

            // include rest of the favorites if no other filter is set
            if (statusFilter === StatusFilter.NONE && buildCycle === BuildCycle.NONE) {
                addAll(favourites.values)
            }
        }
        return apps
    }

    private fun createAppBuildFromCursor(cursor: Cursor): AppBuild? {
        getBuildRunTypeFromCursor(cursor) ?: return null
        return AppBuild(
            cursor.getString(cursor.getColumnIndexOrThrow(Builds.VERSION_CODE)),
            cursor.getString(cursor.getColumnIndexOrThrow(Versions.VERSION_NAME)),
            BuildCycle.valueOf(cursor.getString(cursor.getColumnIndexOrThrow(Builds.BUILD_RUN_TYPE))),
            BuildStatus.valueOf(cursor.getString(cursor.getColumnIndexOrThrow(Builds.STATUS))),
            cursor.getString(cursor.getColumnIndexOrThrow(BuildRuns.DATA_COMMIT_ID))
        )
    }

    private fun createBuildRunFromCursor(cursor: Cursor): BuildRun? {
        val buildRunType = getBuildRunTypeFromCursor(cursor) ?: return null
        val buildRun = BuildRun()
        buildRun.buildCycle = buildRunType
        buildRun.startTimestamp =
            cursor.getLong(cursor.getColumnIndexOrThrow(BuildRuns.START))
        buildRun.endTimestamp =
            cursor.getLong(cursor.getColumnIndexOrThrow(BuildRuns.END))
        buildRun.lastModified =
            Date(cursor.getLong(cursor.getColumnIndexOrThrow(BuildRuns.LAST_MODIFIED)))
        buildRun.lastUpdated =
            Date(cursor.getLong(cursor.getColumnIndexOrThrow(BuildRuns.LAST_UPDATED)))
        buildRun.isMaxBuildTimeReached =
            cursor.getInt(cursor.getColumnIndexOrThrow(BuildRuns.MAX_BUILD_TIME_REACHED)) == 1
        buildRun.subcommand =
            cursor.getString(cursor.getColumnIndexOrThrow(BuildRuns.SUBCOMMAND))
        return buildRun
    }

    private fun getBuildRunTypeFromCursor(cursor: Cursor): BuildCycle? {
        try {
            return BuildCycle.valueOf(cursor.getString(cursor.getColumnIndexOrThrow(BuildRuns.BUILD_RUN_TYPE)))
        } catch (ignored: Exception) {
        }
        return null
    }

    fun getNotificationsFor(
        buildCycle: BuildCycle,
        startTimestamp: Long
    ): MutableSet<AppNotification> {
        val notifiedApps = HashSet<AppNotification>()
        db.query(
            DbConstants.DATABASE_TABLE_NOTIFICATIONS,
            arrayOf(Notifications.ID, Notifications.VERSION_CODE),
            Notifications.BUILD_RUN_TYPE + " = ? AND " + Notifications.START + " = ?",
            arrayOf(buildCycle.name, startTimestamp.toString()),
            null,
            null,
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                notifiedApps.add(
                    AppNotification(
                        cursor.getString(cursor.getColumnIndexOrThrow(Notifications.ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(Notifications.VERSION_CODE))
                    )
                )
            }
        }
        return notifiedApps
    }

    fun saveNotifications(
        buildCycle: BuildCycle,
        startTimestamp: Long,
        notifiedApps: Set<AppNotification?>?
    ) {
        db.beginTransaction()
        db.delete(
            DbConstants.DATABASE_TABLE_NOTIFICATIONS,
            Notifications.BUILD_RUN_TYPE + " = ?",
            arrayOf(buildCycle.name)
        )
        for (appNotification in notifiedApps!!) {
            val values = ContentValues()
            values.put(Notifications.BUILD_RUN_TYPE, buildCycle.name)
            values.put(Notifications.START, startTimestamp)
            values.put(Notifications.ID, appNotification!!.id)
            values.put(Notifications.VERSION_CODE, appNotification.versionCode)
            db.insert(DbConstants.DATABASE_TABLE_NOTIFICATIONS, null, values)
        }
        db.setTransactionSuccessful()
        db.endTransaction()
    }

    fun findApps(search: String): List<App> {
        return buildList {
            db.rawQuery(
                "SELECT * FROM " + DATABASE_TABLE_APPS + " WHERE " + Apps.ID + " LIKE ? OR " + Apps.NAME + " LIKE ?",
                arrayOf("%$search%", "%$search%")
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    add(createAppFromCursor(cursor))
                }
            }
        }
    }

    companion object {
        private val TAG = DbAdapter::class.java.simpleName
    }
}
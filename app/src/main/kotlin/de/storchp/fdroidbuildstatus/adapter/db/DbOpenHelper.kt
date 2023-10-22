package de.storchp.fdroidbuildstatus.adapter.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import de.storchp.fdroidbuildstatus.adapter.db.DbConstants.APPS
import de.storchp.fdroidbuildstatus.adapter.db.DbConstants.BUILDS
import de.storchp.fdroidbuildstatus.adapter.db.DbConstants.BUILD_RUNS
import de.storchp.fdroidbuildstatus.adapter.db.DbConstants.DISABLED
import de.storchp.fdroidbuildstatus.adapter.db.DbConstants.NEEDS_UPDATE
import de.storchp.fdroidbuildstatus.adapter.db.DbConstants.NOTIFICATIONS
import de.storchp.fdroidbuildstatus.adapter.db.DbConstants.VERSIONS

internal class DbOpenHelper(context: Context?) :
    SQLiteOpenHelper(context, DbConstants.DATABASE_NAME, null, DATABASE_VERSION) {
    override fun onCreate(db: SQLiteDatabase) {
        Log.i(TAG, "Creating database")
        db.execSQL(CREATE_STATEMENT_APPS)
        db.execSQL(CREATE_STATEMENT_BUILD_RUNS)
        db.execSQL(CREATE_STATEMENT_BUILDS)
        db.execSQL(CREATE_STATEMENT_VERSIONS)
        db.execSQL(CREATE_STATEMENT_NOTIFICATIONS)
        Log.i(TAG, "Database structure created.")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        Log.w(TAG, "Upgrade database from version$oldVersion to $newVersion")
        db.beginTransaction()
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + DbConstants.DATABASE_TABLE_APPS + " ADD COLUMN " + APPS.NAME + " TEXT")
        }
        if (oldVersion < 3) {
            db.execSQL(CREATE_STATEMENT_BUILD_RUNS)
            db.execSQL(CREATE_STATEMENT_BUILDS)
        }
        if (oldVersion == 3) {
            db.execSQL("ALTER TABLE " + DbConstants.DATABASE_TABLE_BUILD_RUNS + " ADD COLUMN " + BUILD_RUNS.MAX_BUILD_TIME_REACHED + " INTEGER")
        }
        if (oldVersion in 3..4) {
            db.execSQL("ALTER TABLE " + DbConstants.DATABASE_TABLE_BUILD_RUNS + " ADD COLUMN " + BUILD_RUNS.SUBCOMMAND + " TEXT")
        }
        if (oldVersion in 3..5) {
            db.execSQL("ALTER TABLE " + DbConstants.DATABASE_TABLE_BUILD_RUNS + " ADD COLUMN " + BUILD_RUNS.DATA_COMMIT_ID + " TEXT")
        }
        if (oldVersion in 3..6) {
            db.execSQL("ALTER TABLE " + DbConstants.DATABASE_TABLE_BUILDS + " ADD COLUMN sourceCode TEXT")
        }
        if (oldVersion < 9) {
            if (!isTableExists(db, DbConstants.DATABASE_TABLE_DISABLED)) {
                db.execSQL(CREATE_STATEMENT_DISABLED)
            }
            if (!isTableExists(db, DbConstants.DATABASE_TABLE_NEEDS_UPDATE)) {
                db.execSQL(CREATE_STATEMENT_NEEDS_UPDATE)
            }
        }
        if (oldVersion < 10) {
            db.execSQL("ALTER TABLE " + DbConstants.DATABASE_TABLE_APPS + " ADD COLUMN " + APPS.DISABLED + " INTEGER")
            db.execSQL("ALTER TABLE " + DbConstants.DATABASE_TABLE_APPS + " ADD COLUMN " + APPS.NEEDS_UPDATE + " INTEGER")
            db.execSQL("UPDATE " + DbConstants.DATABASE_TABLE_APPS + " SET " + APPS.DISABLED + " = 1 WHERE " + APPS.ID + " IN (SELECT " + DISABLED.ID + " FROM " + DbConstants.DATABASE_TABLE_DISABLED + ")")
            db.execSQL("UPDATE " + DbConstants.DATABASE_TABLE_APPS + " SET " + APPS.NEEDS_UPDATE + " = 1 WHERE " + APPS.ID + " IN (SELECT " + NEEDS_UPDATE.ID + " FROM " + DbConstants.DATABASE_TABLE_NEEDS_UPDATE + ")")
            if (isTableExists(db, DbConstants.DATABASE_TABLE_DISABLED)) {
                db.execSQL("DROP TABLE " + DbConstants.DATABASE_TABLE_DISABLED)
            }
            if (isTableExists(db, DbConstants.DATABASE_TABLE_NEEDS_UPDATE)) {
                db.execSQL("DROP TABLE " + DbConstants.DATABASE_TABLE_NEEDS_UPDATE)
            }
        }
        if (oldVersion < 11) {
            db.execSQL(CREATE_STATEMENT_NOTIFICATIONS)
        }
        if (oldVersion < 12) {
            db.execSQL("ALTER TABLE " + DbConstants.DATABASE_TABLE_APPS + " ADD COLUMN " + APPS.SOURCE_CODE + " TEXT")
        }
        if (oldVersion < 13) {
            db.execSQL(CREATE_STATEMENT_VERSIONS)
            db.execSQL(
                "INSERT INTO " + DbConstants.DATABASE_TABLE_VERSIONS + " (" + VERSIONS.ID + ", " + VERSIONS.VERSION_CODE + ", " + VERSIONS.VERSION_NAME + ")" +
                        " SELECT " + BUILDS.ID + ", " + BUILDS.VERSION_CODE + ", MAX(" + BUILDS.VERSION + ")" +
                        " FROM " + DbConstants.DATABASE_TABLE_BUILDS +
                        " WHERE " + BUILDS.VERSION + " IS NOT NULL" +
                        " GROUP BY " + BUILDS.ID + ", " + BUILDS.VERSION_CODE
            )
        }
        if (oldVersion < 14) {
            db.execSQL("ALTER TABLE " + DbConstants.DATABASE_TABLE_APPS + " ADD COLUMN " + APPS.ARCHIVED + " INTEGER")
            db.execSQL("ALTER TABLE " + DbConstants.DATABASE_TABLE_APPS + " ADD COLUMN " + APPS.NO_PACKAGES + " INTEGER")
            db.execSQL("ALTER TABLE " + DbConstants.DATABASE_TABLE_APPS + " ADD COLUMN " + APPS.NO_UPDATE_CHECK + " INTEGER")
        }
        db.setTransactionSuccessful()
        db.endTransaction()
    }

    private fun isTableExists(db: SQLiteDatabase, tableName: String): Boolean {
        db.rawQuery(
            "SELECT DISTINCT tbl_name FROM sqlite_master WHERE tbl_name = ?",
            arrayOf(tableName)
        ).use { cursor ->
            return if (cursor != null) {
                cursor.count > 0
            } else false
        }
    }

    companion object {
        private val TAG = DbOpenHelper::class.java.simpleName
        private const val DATABASE_VERSION = 14
        private const val CREATE_STATEMENT_APPS =
            ("CREATE TABLE " + DbConstants.DATABASE_TABLE_APPS + " ("
                    + APPS.ID + " TEXT PRIMARY KEY,"
                    + APPS.NAME + " TEXT,"
                    + APPS.FAVOURITE + " INTEGER,"
                    + APPS.DISABLED + " INTEGER,"
                    + APPS.NEEDS_UPDATE + " INTEGER,"
                    + APPS.SOURCE_CODE + " TEXT,"
                    + APPS.ARCHIVED + " INTEGER,"
                    + APPS.NO_PACKAGES + " INTEGER,"
                    + APPS.NO_UPDATE_CHECK + " INTEGER)")
        private const val CREATE_STATEMENT_BUILD_RUNS =
            ("CREATE TABLE " + DbConstants.DATABASE_TABLE_BUILD_RUNS + " ("
                    + BUILD_RUNS.BUILD_RUN_TYPE + " TEXT PRIMARY KEY,"
                    + BUILD_RUNS.START + " INTEGER,"
                    + "\"" + BUILD_RUNS.END + "\"" + " INTEGER,"
                    + BUILD_RUNS.LAST_MODIFIED + " INTEGER,"
                    + BUILD_RUNS.LAST_UPDATED + " INTEGER,"
                    + BUILD_RUNS.MAX_BUILD_TIME_REACHED + " INTEGER,"
                    + BUILD_RUNS.SUBCOMMAND + " TEXT,"
                    + BUILD_RUNS.DATA_COMMIT_ID + " TEXT)")
        private const val CREATE_STATEMENT_BUILDS =
            ("CREATE TABLE " + DbConstants.DATABASE_TABLE_BUILDS + " ("
                    + BUILDS.BUILD_RUN_TYPE + " TEXT,"
                    + BUILDS.ID + " TEXT,"
                    + BUILDS.VERSION_CODE + " TEXT,"
                    + BUILDS.STATUS + " TEXT,"
                    + BUILDS.LOG + " TEXT,"
                    + "PRIMARY KEY (" + BUILDS.BUILD_RUN_TYPE + ", " + BUILDS.ID + ", " + BUILDS.VERSION_CODE + "))")
        private const val CREATE_STATEMENT_VERSIONS =
            ("CREATE TABLE " + DbConstants.DATABASE_TABLE_VERSIONS + " ("
                    + VERSIONS.ID + " TEXT,"
                    + VERSIONS.VERSION_CODE + " TEXT,"
                    + VERSIONS.VERSION_NAME + " TEXT,"
                    + "PRIMARY KEY (" + VERSIONS.ID + ", " + VERSIONS.VERSION_CODE + "))")
        private const val CREATE_STATEMENT_DISABLED =
            ("CREATE TABLE " + DbConstants.DATABASE_TABLE_DISABLED + " ("
                    + APPS.ID + " TEXT PRIMARY KEY)")
        private const val CREATE_STATEMENT_NEEDS_UPDATE =
            ("CREATE TABLE " + DbConstants.DATABASE_TABLE_NEEDS_UPDATE + " ("
                    + APPS.ID + " TEXT PRIMARY KEY)")
        private const val CREATE_STATEMENT_NOTIFICATIONS =
            ("CREATE TABLE " + DbConstants.DATABASE_TABLE_NOTIFICATIONS + " ("
                    + NOTIFICATIONS.BUILD_RUN_TYPE + " TEXT,"
                    + NOTIFICATIONS.START + " INTEGER,"
                    + NOTIFICATIONS.ID + " TEXT,"
                    + NOTIFICATIONS.VERSION_CODE + " TEXT,"
                    + "PRIMARY KEY (" + NOTIFICATIONS.BUILD_RUN_TYPE + ", " + NOTIFICATIONS.START + ", " + NOTIFICATIONS.ID + ", " + NOTIFICATIONS.VERSION_CODE + "))")
    }
}
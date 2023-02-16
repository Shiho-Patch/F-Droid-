package de.storchp.fdroidbuildstatus.model

import de.storchp.fdroidbuildstatus.R
import de.storchp.fdroidbuildstatus.adapter.ApiCallback
import de.storchp.fdroidbuildstatus.adapter.fdroid.BaseCommandResult
import de.storchp.fdroidbuildstatus.adapter.fdroid.FdroidClient
import de.storchp.fdroidbuildstatus.utils.Constants
import java.util.*

enum class BuildRunType(val isUpdatable: Boolean, val iconRes: Int) {
    RUNNING(true, R.drawable.ic_directions_run_24px) {
        override fun getBuildRun(
            fdroidClient: FdroidClient,
            callback: ApiCallback<BaseCommandResult?>?
        ) {
            fdroidClient.getRunningBuildRun(callback)
        }

        override fun needsUpdate(lastModifiedTime: Long, lastUpdated: Date?): Boolean {
            return (System.currentTimeMillis() - lastModifiedTime > Constants.TIME.ONE_HOUR
                    && lastUpdateExpired(lastUpdated))
        }
    },
    FINISHED(true, R.drawable.ic_history_24px) {
        override fun getBuildRun(
            fdroidClient: FdroidClient,
            callback: ApiCallback<BaseCommandResult?>?
        ) {
            fdroidClient.getFinishedBuildRun(callback)
        }

        override fun needsUpdate(lastModifiedTime: Long, lastUpdated: Date?): Boolean {
            return (System.currentTimeMillis() - lastModifiedTime > Constants.TIME.ONE_DAY
                    && lastUpdateExpired(lastUpdated))
        }
    },
    NONE(false, 0) {
        override fun getBuildRun(
            fdroidClient: FdroidClient,
            callback: ApiCallback<BaseCommandResult?>?
        ) {
            throw IllegalStateException("")
        }

        override fun needsUpdate(lastModifiedTime: Long, lastUpdated: Date?): Boolean {
            return false
        }
    };

    abstract fun getBuildRun(
        fdroidClient: FdroidClient,
        callback: ApiCallback<BaseCommandResult?>?
    )

    abstract fun needsUpdate(lastModifiedTime: Long, lastUpdated: Date?): Boolean

    companion object {
        private fun lastUpdateExpired(lastUpdated: Date?): Boolean {
            return lastUpdated == null || System.currentTimeMillis() - lastUpdated.time > Constants.TIME.ONE_HOUR
        }
    }
}
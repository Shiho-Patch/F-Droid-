package de.storchp.fdroidbuildstatus.adapter.fdroid

import java.util.*

class FdroidBuildRun {
    private val failedBuilds = FailedBuilds()
    val successfulBuildIds: Set<SuccessBuildIdItem?> = HashSet()
    val fdroiddata = FdroidData()
    val endTimestamp: Long = 0
    val startTimestamp: Long = 0
    var lastModified: Date? = null
    val isMaxBuildTimeReached = false
    val subcommand: String? = null
    val failedBuildItems: Set<FailedBuildItem?>
        get() = failedBuilds.getFailedBuildItems()
    val allBuilds: List<BuildItem?>
        get() {
            val allBuilds: MutableList<BuildItem?> = ArrayList(failedBuilds.getFailedBuildItems())
            allBuilds.addAll(successfulBuildIds)
            return allBuilds
        }
}
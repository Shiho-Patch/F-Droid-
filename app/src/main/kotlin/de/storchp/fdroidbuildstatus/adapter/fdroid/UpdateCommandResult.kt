package de.storchp.fdroidbuildstatus.adapter.fdroid

class UpdateCommandResult : BaseCommandResult() {
    private val failedBuilds = MissingBuilds()

    val missingBuildItems: Set<MissingBuildItem?>
        get() = failedBuilds.getFailedBuildItems()
    
    val archivePolicy0: Set<String> = HashSet()
    val disabled: Set<String> = HashSet()
    val needsUpdate: Set<String> = HashSet()
    val noPackages: Set<String> = HashSet()
    val noUpdateCheck: Set<String> = HashSet()
}
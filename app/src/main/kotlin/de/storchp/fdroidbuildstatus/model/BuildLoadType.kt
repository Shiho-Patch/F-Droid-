package de.storchp.fdroidbuildstatus.model

enum class BuildLoadType(val buildRunType: BuildRunType?) {
    RUNNING(BuildRunType.RUNNING),
    FINISHED(BuildRunType.BUILD),
    MERGED(null);

}
package de.storchp.fdroidbuildstatus.model

enum class BuildLoadType(vararg buildRunTypes: BuildRunType) {
    RUNNING(BuildRunType.RUNNING) {
        override fun toggle(): BuildLoadType {
            return FINISHED
        }
    },
    FINISHED(BuildRunType.BUILD, BuildRunType.UPDATE) {
        override fun toggle(): BuildLoadType {
            return MERGED
        }
    },
    MERGED(BuildRunType.BUILD, BuildRunType.RUNNING, BuildRunType.UPDATE) {
        override fun toggle(): BuildLoadType {
            return RUNNING
        }
    };

    val buildRunTypes: Set<BuildRunType>

    init {
        this.buildRunTypes = java.util.Set.of(*buildRunTypes)
    }

    abstract fun toggle(): BuildLoadType?
}
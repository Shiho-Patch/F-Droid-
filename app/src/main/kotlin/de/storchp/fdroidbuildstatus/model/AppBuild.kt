package de.storchp.fdroidbuildstatus.model

import de.storchp.fdroidbuildstatus.utils.FormatUtils

data class AppBuild @JvmOverloads constructor(
    val versionCode: String,
    var versionName: String? = null,
    var buildRunType: BuildRunType = BuildRunType.NONE,
    var status: BuildStatus = BuildStatus.UNKNOWN,
    var dataCommitId: String? = null
) : Comparable<AppBuild> {

    val fullVersion: String
        get() = FormatUtils.formatVersion(versionCode, versionName)

    fun getMetadataUri(metadataLinkType: MetadataLinkType, id: String): String {
        return metadataLinkType.metadataBaseUri + (if (dataCommitId == null) "master" else dataCommitId) + "/metadata/" + id + ".yml"
    }

    override fun compareTo(other: AppBuild): Int {
        val buildRunTypeCompare = buildRunType.compareTo(other.buildRunType)
        return if (buildRunTypeCompare != 0) {
            buildRunTypeCompare
        } else -Integer.compare(
            versionCode.toInt(),
            other.versionCode.toInt()
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as AppBuild

        if (versionCode != other.versionCode) return false
        if (buildRunType != other.buildRunType) return false

        return true
    }

    override fun hashCode(): Int {
        var result = versionCode.hashCode()
        result = 31 * result + buildRunType.hashCode()
        return result
    }

    val versionCodeAndStatusKey: String
        get() = versionCode + status.name

}
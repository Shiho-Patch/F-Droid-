package de.storchp.fdroidbuildstatus.model;

import android.content.Context;

import java.util.Objects;

import de.storchp.fdroidbuildstatus.utils.FormatUtils;

public class AppBuild implements Comparable<AppBuild> {

    private String version;
    private String versionCode;
    private BuildStatus status = BuildStatus.UNKNOWN;
    private BuildRunType buildRunType = BuildRunType.NONE;
    private String metadatapath;
    private String dataCommitId;

    public AppBuild() {
        super();
    }

    public String getFullVersion(Context context) {
        return context.getString(status.getVersionPrefixResId())
                + FormatUtils.formatVersion(versionCode, version);
    }

    public BuildStatus getStatus() {
        return status;
    }

    public void setStatus(BuildStatus status) {
        this.status = status;
    }

    public BuildRunType getBuildRunType() {
        return buildRunType;
    }

    public void setBuildRunType(BuildRunType buildRunType) {
        this.buildRunType = buildRunType;
    }

    public void setDataCommitId(String dataCommitId) {
        this.dataCommitId = dataCommitId;
    }

    public String getMetadatapath() {
        return metadatapath;
    }

    public void setMetadatapath(String metadatapath) {
        this.metadatapath = metadatapath;
    }

    public String getMetadataUri(MetadataLinkType metadataLinkType, String id) {
        String metadataUri = metadataLinkType.getMetadataBaseUri() + (dataCommitId == null ? "master" : dataCommitId);
        metadataUri += metadatapath == null ? "/metadata/" + id + ".yml" : metadatapath;
        return metadataUri;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getVersionCode() {
        return versionCode;
    }

    public void setVersionCode(String versionCode) {
        this.versionCode = versionCode;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AppBuild appBuild = (AppBuild) o;
        return Objects.equals(versionCode, appBuild.versionCode) &&
                buildRunType == appBuild.buildRunType;
    }

    @Override
    public int hashCode() {
        return Objects.hash(versionCode, buildRunType);
    }

    @Override
    public int compareTo(AppBuild o) {
        int buildRunTypeCompare = buildRunType.compareTo(o.getBuildRunType());
        if (buildRunTypeCompare != 0) {
            return buildRunTypeCompare;
        }

        return -Integer.compare(Integer.parseInt(versionCode), Integer.parseInt(o.getVersionCode()));
    }

}

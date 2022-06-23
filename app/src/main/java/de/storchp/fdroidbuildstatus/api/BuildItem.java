package de.storchp.fdroidbuildstatus.api;

import static de.storchp.fdroidbuildstatus.utils.FormatUtils.getNameFromSource;

import android.text.TextUtils;

import com.google.gson.annotations.SerializedName;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import de.storchp.fdroidbuildstatus.model.BuildRunType;
import de.storchp.fdroidbuildstatus.model.BuildStatus;

public class BuildItem {

    private String id;
    @SerializedName("AutoName")
    private String autoName;
    @SerializedName("Name")
    private String name;
    @SerializedName("CurrentVersion")
    private String currentVersion;
    @SerializedName("CurrentVersionCode")
    private String currentVersionCode;
    private BuildStatus status = BuildStatus.UNKNOWN;
    private BuildRunType buildRunType = BuildRunType.NONE;
    private String metadatapath;
    @SerializedName("SourceCode")
    private String sourceCode;
    @SerializedName("Builds")
    private final Set<Build> builds = new HashSet<>();

    public BuildItem() {
        super();
    }

    public String getAppName() {
        if (!TextUtils.isEmpty(name)) {
            return name;
        }
        if (!TextUtils.isEmpty(autoName) && !autoName.startsWith("${")) {
            return autoName;
        }
        return getNameFromSource(getSourceCode());
    }

    public boolean hasProperName() {
        return !TextUtils.isEmpty(name) || (!TextUtils.isEmpty(autoName) && !autoName.startsWith("${"));
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public void setCurrentVersion(String currentVersion) {
        this.currentVersion = currentVersion;
    }

    public String getCurrentVersion() {
        return this.currentVersion;
    }

    public void setCurrentVersionCode(String currentVersionCode) {
        this.currentVersionCode = currentVersionCode;
    }

    public String getCurrentVersionCode() {
        return currentVersionCode;
    }

    public BuildStatus getStatus() {
        return status;
    }

    public void setStatus(BuildStatus status) {
        this.status = status;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BuildRunType getBuildRunType() {
        return buildRunType;
    }

    public void setBuildRunType(BuildRunType buildRunType) {
        this.buildRunType = buildRunType;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BuildItem)) return false;
        BuildItem buildItem = (BuildItem) o;
        return Objects.equals(id, buildItem.id) &&
                Objects.equals(currentVersionCode, buildItem.currentVersionCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, currentVersionCode);
    }

    public String getMetadatapath() {
        return metadatapath;
    }

    public void setMetadatapath(String metadatapath) {
        this.metadatapath = metadatapath;
    }

    public String getSourceCode() {
        return sourceCode;
    }

    public void setSourceCode(String sourceCode) {
        this.sourceCode = sourceCode;
    }

    public Set<Build> getBuilds() {
        return builds;
    }

}

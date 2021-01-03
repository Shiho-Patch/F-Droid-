package de.storchp.fdroidbuildstatus.model;

import com.google.gson.annotations.SerializedName;

public class BuildItem {
    private String id;
    @SerializedName("AutoName") private String autoName;
    @SerializedName("CurrentVersion") private String currentVersion;
    @SerializedName("CurrentVersionCode") private String currentVersionCode;

    public String getAutoName() {
        return autoName;
    }

    public void setAutoName(String autoName) {
        this.autoName = autoName;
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

    public String getFullVersion() {
        return currentVersionCode + (currentVersion != null ? " (" + currentVersion + ")" : "");
    }
}

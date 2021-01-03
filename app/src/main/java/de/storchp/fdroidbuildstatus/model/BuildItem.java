package de.storchp.fdroidbuildstatus.model;

import com.google.gson.annotations.SerializedName;

import de.storchp.fdroidbuildstatus.R;

public class BuildItem {
    private String id;
    @SerializedName("AutoName") private String autoName;
    @SerializedName("CurrentVersion") private String currentVersion;
    @SerializedName("CurrentVersionCode") private String currentVersionCode;
    private int statusIcon = R.drawable.ic_check_24px;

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

    public int getStatusIcon() {
        return statusIcon;
    }

    public void setStatusIcon(int statusIcon) {
        this.statusIcon = statusIcon;
    }
}

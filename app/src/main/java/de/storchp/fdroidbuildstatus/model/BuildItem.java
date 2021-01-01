package de.storchp.fdroidbuildstatus.model;

public class BuildItem {
    private String id;
    private String appName;
    private String currentVersion;
    private String currentVersionCode;

    public String getAppName() {
        return appName;
    }

    public void setAppName(String appName) {
        this.appName = appName;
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
        return currentVersion + " - " + currentVersionCode;
    }
}

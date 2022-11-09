package de.storchp.fdroidbuildstatus.adapter.fdroid;

import java.util.Objects;

import de.storchp.fdroidbuildstatus.model.BuildStatus;

public class BuildItem {

    private final String id;
    private final String versionCode;
    private final BuildStatus status;

    public BuildItem(String id, String versionCode, BuildStatus status) {
        this.id = id;
        this.versionCode = versionCode;
        this.status = status;
    }

    public String getId() {
        return id;
    }

    public String getVersionCode() {
        return versionCode;
    }

    public BuildStatus getStatus() {
        return status;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BuildItem)) return false;
        BuildItem buildItem = (BuildItem) o;
        return Objects.equals(id, buildItem.id) &&
                Objects.equals(versionCode, buildItem.versionCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, versionCode);
    }

}

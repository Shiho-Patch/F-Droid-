package de.storchp.fdroidbuildstatus.model;

import java.util.List;

public class BuildStatus {

    private List<BuildItem> successfulBuilds;

    private long endTimestamp;

    public List<BuildItem> getSuccessfulBuilds() {
        return successfulBuilds;
    }

    public void setSuccessfulBuilds(List<BuildItem> successfulBuilds) {
        this.successfulBuilds = successfulBuilds;
    }

    public long getEndTimestamp() {
        return endTimestamp;
    }

    public void setEndTimestamp(long endTimestamp) {
        this.endTimestamp = endTimestamp;
    }

}

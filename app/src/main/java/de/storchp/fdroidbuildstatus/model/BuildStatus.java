package de.storchp.fdroidbuildstatus.model;

import java.util.ArrayList;
import java.util.List;

public class BuildStatus {

    private List<BuildItem> successfulBuilds;

    private List<FailedBuildItem> failedBuilds;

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

    public List<FailedBuildItem> getFailedBuilds() {
        return failedBuilds;
    }

    public void setFailedBuilds(List<FailedBuildItem> failedBuilds) {
        this.failedBuilds = failedBuilds;
    }

    public List<BuildItem> getAllBuilds() {
        List<BuildItem> allBuilds = new ArrayList<>(failedBuilds);
        allBuilds.addAll(successfulBuilds);
        return allBuilds;
    }
}

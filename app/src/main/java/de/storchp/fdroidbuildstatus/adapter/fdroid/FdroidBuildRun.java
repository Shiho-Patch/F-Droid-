package de.storchp.fdroidbuildstatus.adapter.fdroid;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class FdroidBuildRun {

    private final Set<SuccessBuildItem> successfulBuilds = new HashSet<>();
    private final FailedBuilds failedBuilds = new FailedBuilds();
    private final Set<SuccessBuildIdItem> successfulBuildIds = new HashSet<>();
    private final FdroidData fdroiddata = new FdroidData();
    private long endTimestamp;
    private long startTimestamp;
    private Date lastModified;
    private boolean maxBuildTimeReached;
    private String subcommand;

    public Set<SuccessBuildItem> getSuccessfulBuilds() {
        return successfulBuilds;
    }

    public Set<SuccessBuildIdItem> getSuccessfulBuildIds() {
        return successfulBuildIds;
    }

    public Set<FailedBuildItem> getFailedBuildItems() {
        return failedBuilds.getFailedBuildItems();
    }

    public List<BuildItem> getAllBuilds() {
        List<BuildItem> allBuilds = new ArrayList<>(failedBuilds.getFailedBuildItems());
        allBuilds.addAll(successfulBuildIds);
        return allBuilds;
    }

    public String findVersionNameFor(String id, String versionCode) {
        return successfulBuilds.stream()
                .filter(i -> i.getId().equals(id))
                .flatMap(i -> i.getBuilds().stream())
                .filter(b -> b.getVersionCode().equals(versionCode))
                .map(Build::getVersionName)
                .findFirst().orElse(null);
    }

    public FdroidData getFdroiddata() {
        return fdroiddata;
    }

    public long getEndTimestamp() {
        return endTimestamp;
    }

    public long getStartTimestamp() {
        return startTimestamp;
    }

    public boolean isMaxBuildTimeReached() {
        return maxBuildTimeReached;
    }

    public String getSubcommand() {
        return subcommand;
    }

    public Date getLastModified() {
        return lastModified;
    }

    public void setLastModified(final Date lastModified) {
        this.lastModified = lastModified;
    }
}

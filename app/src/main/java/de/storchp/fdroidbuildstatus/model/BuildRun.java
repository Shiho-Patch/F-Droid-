package de.storchp.fdroidbuildstatus.model;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class BuildRun {

    private final Set<BuildItem> unknownBuildsOfFavourites = new HashSet<>();

    private final Set<SuccessBuildItem> successfulBuilds = new HashSet<>();

    private final Set<FailedBuildItem> failedBuilds = new HashSet<>();

    private final Set<SuccessBuildIdItem> successfulBuildIds = new HashSet<>();

    private long endTimestamp = 0;
    private long startTimestamp = 0;
    private Date lastModified = new Date();
    private BuildRunType buildRunType = BuildRunType.NONE;
    private Date lastUpdated = new Date();
    private boolean maxBuildTimeReached = false;
    private String subcommand;
    private final FdroidData fdroiddata = new FdroidData();

    public Set<SuccessBuildItem> getSuccessfulBuilds() {
        return successfulBuilds;
    }

    public long getEndTimestamp() {
        return endTimestamp;
    }

    public void setEndTimestamp(final long endTimestamp) {
        this.endTimestamp = endTimestamp;
    }

    public Set<FailedBuildItem> getFailedBuilds() {
        return failedBuilds;
    }

    public List<BuildItem> getAllBuilds(final boolean addFavouritesAsUnknown) {
        final List<BuildItem> allBuilds = new ArrayList<>(failedBuilds);
        allBuilds.addAll(successfulBuilds);
        if (addFavouritesAsUnknown) {
            allBuilds.addAll(unknownBuildsOfFavourites);
        }

        return allBuilds;
    }

    /**
     * Merge DB info about apps with current BuildStatus
     */
    public void merge(final Map<String, App> apps, final boolean showFavouritesWithoutBuildStatus) {
        unknownBuildsOfFavourites.clear();
        for (final App app : apps.values()) {
            if (app.isFavourite()) {
                BuildItem buildItem = BuildItem.findById(successfulBuilds, app.getId());
                if (buildItem == null) {
                    buildItem = BuildItem.findById(failedBuilds, app.getId());
                }
                if (buildItem == null && showFavouritesWithoutBuildStatus) {
                    unknownBuildsOfFavourites.add(new BuildItem(app));
                }
            }
        }
        BuildItem.merge(successfulBuilds, apps);
        BuildItem.merge(failedBuilds, apps);
    }

    public long getStartTimestamp() {
        return startTimestamp;
    }

    public void setStartTimestamp(final long startTimestamp) {
        this.startTimestamp = startTimestamp;
    }

    public void setLastModified(final Date lastModified) {
        this.lastModified = lastModified;
    }

    public Date getLastModified() {
        return lastModified;
    }

    public void setBuildRunType(final BuildRunType buildRunType) {
        this.buildRunType = buildRunType;
        for (final BuildItem item : failedBuilds) {
            item.setBuildRunType(buildRunType);
        }
        for (final BuildItem item : successfulBuildIds) {
            item.setBuildRunType(buildRunType);
        }
    }

    public BuildRunType getBuildRunType() {
        return buildRunType;
    }

    public void setLastUpdated(final Date lastUpdated) {
        this.lastUpdated = lastUpdated;
    }

    public Date getLastUpdated() {
        return lastUpdated;
    }

    public boolean needsUpdate() {
        return buildRunType.needsUpdate(lastModified.getTime(), lastUpdated);
    }

    public void merge(final BuildRun buildRun) {
        successfulBuilds.addAll(buildRun.successfulBuilds);
        failedBuilds.addAll(buildRun.failedBuilds);
    }

    public boolean isMaxBuildTimeReached() {
        return maxBuildTimeReached;
    }

    public void setMaxBuildTimeReached(final boolean maxBuildTimeReached) {
        this.maxBuildTimeReached = maxBuildTimeReached;
    }

    public String getSubcommand() {
        return subcommand;
    }

    public void setSubcommand(final String subcommand) {
        this.subcommand = subcommand;
    }

    public FdroidData getFdroiddata() {
        return fdroiddata;
    }

    public Set<SuccessBuildIdItem> getSuccessfulBuildIds() {
        return successfulBuildIds;
    }
}

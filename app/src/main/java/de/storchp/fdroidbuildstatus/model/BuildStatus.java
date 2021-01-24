package de.storchp.fdroidbuildstatus.model;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

public class BuildStatus {

    private final List<BuildItem> unknownBuildsOfFavourites = new ArrayList<>();

    private final List<SuccessBuildItem> successfulBuilds = new ArrayList<>();

    private final List<FailedBuildItem> failedBuilds = new ArrayList<>();

    private long endTimestamp = 0;
    private long startTimestamp = 0;
    private Date lastModified;

    public List<SuccessBuildItem> getSuccessfulBuilds() {
        return successfulBuilds;
    }

    public long getEndTimestamp() {
        return endTimestamp;
    }

    public void setEndTimestamp(final long endTimestamp) {
        this.endTimestamp = endTimestamp;
    }

    public List<FailedBuildItem> getFailedBuilds() {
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
    public void merge(final Map<String, App> apps) {
        unknownBuildsOfFavourites.clear();
        for (final App app : apps.values()) {
            if (app.isFavourite()) {
                BuildItem buildItem = BuildItem.findById(successfulBuilds, app.getId());
                if (buildItem == null) {
                    buildItem = BuildItem.findById(failedBuilds, app.getId());
                }
                if (buildItem == null) {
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
}

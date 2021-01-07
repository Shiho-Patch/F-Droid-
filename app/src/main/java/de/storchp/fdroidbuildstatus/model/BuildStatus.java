package de.storchp.fdroidbuildstatus.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class BuildStatus {

    private List<BuildItem> unknownBuildsOfFavourites = new ArrayList<>();

    private List<SuccessBuildItem> successfulBuilds = new ArrayList<>();

    private List<FailedBuildItem> failedBuilds = new ArrayList<>();

    private long endTimestamp;

    public List<SuccessBuildItem> getSuccessfulBuilds() {
        return successfulBuilds;
    }

    public void setSuccessfulBuilds(final List<SuccessBuildItem> successfulBuilds) {
        this.successfulBuilds = successfulBuilds;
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

    public void setFailedBuilds(final List<FailedBuildItem> failedBuilds) {
        this.failedBuilds = failedBuilds;
    }

    public List<BuildItem> getAllBuilds() {
        final List<BuildItem> allBuilds = new ArrayList<>(failedBuilds);
        allBuilds.addAll(successfulBuilds);
        allBuilds.addAll(unknownBuildsOfFavourites);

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

}

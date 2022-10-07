package de.storchp.fdroidbuildstatus.api;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import de.storchp.fdroidbuildstatus.model.BuildRun;
import de.storchp.fdroidbuildstatus.model.BuildRunType;

public class FDroidBuildRun extends BuildRun {

    private final Set<SuccessBuildItem> successfulBuilds = new HashSet<>();

    private FailedBuilds failedBuilds;

    private final Set<SuccessBuildIdItem> successfulBuildIds = new HashSet<>();

    private final FdroidData fdroiddata = new FdroidData();

    public Set<SuccessBuildItem> getSuccessfulBuilds() {
        return successfulBuilds;
    }

    public Set<FailedBuildItem> getFailedBuildItems() {
        return failedBuilds.getFailedBuildItems();
    }

    public List<BuildItem> getAllBuilds() {
        List<BuildItem> allBuilds = new ArrayList<>(failedBuilds.getFailedBuildItems());
        allBuilds.addAll(successfulBuildIds);
        return allBuilds;
    }

    public void setBuildRunType(BuildRunType buildRunType) {
        super.setBuildRunType(buildRunType);
        failedBuilds.getFailedBuildItems().forEach(i -> i.setBuildRunType(buildRunType));
        successfulBuildIds.forEach(i -> i.setBuildRunType(buildRunType));
    }

    public void merge(FDroidBuildRun buildRun) {
        successfulBuilds.addAll(buildRun.successfulBuilds);
        failedBuilds.getFailedBuildItems().addAll(buildRun.failedBuilds.getFailedBuildItems());
    }

    public FdroidData getFdroiddata() {
        return fdroiddata;
    }

    public Set<SuccessBuildIdItem> getSuccessfulBuildIds() {
        return successfulBuildIds;
    }

    public int getSuccessCount() {
        return successfulBuildIds.size();
    }

    public void setSuccessCount(int successCount) {
        // ignored
    }

    public int getFailedCount() {
        return failedBuilds.getFailedBuildItems().size();
    }

    public void setFailedCount(int failedCount) {
        // ignored
    }

    public String getCommitId() {
        return fdroiddata.getCommitId();
    }

    public void setCommitId(String commitId) {
        this.fdroiddata.setCommitId(commitId);
    }

    public String findVersionFor(String id, String versionCode) {
        return successfulBuilds.stream()
                .filter(i -> i.getId().equals(id))
                .flatMap(i -> i.getBuilds().stream())
                .filter(b -> b.getVersionCode().equals(versionCode))
                .map(Build::getVersionName)
                .findFirst().orElse(null);
    }

}

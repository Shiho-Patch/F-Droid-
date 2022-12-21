package de.storchp.fdroidbuildstatus.adapter.fdroid;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class FdroidBuildRun {

    private final FailedBuilds failedBuilds = new FailedBuilds();
    private final Set<SuccessBuildIdItem> successfulBuildIds = new HashSet<>();
    private final FdroidData fdroiddata = new FdroidData();
    private long endTimestamp;
    private long startTimestamp;
    private Date lastModified;
    private boolean maxBuildTimeReached;
    private List<String> commandLine;
    private String subcommand;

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
        if (isDeployWebsiteCommand()) {
            return "website";
        }
        return subcommand;
    }

    private boolean isDeployWebsiteCommand() {
        return commandLine != null && commandLine.size() > 0 && commandLine.get(0).contains("deploy-to-f-droid.org");
    }

    public Date getLastModified() {
        return lastModified;
    }

    public void setLastModified(final Date lastModified) {
        this.lastModified = lastModified;
    }

    public List<String> getCommandLine() {
        return commandLine;
    }

    public void setCommandLine(final List<String> commandLine) {
        this.commandLine = commandLine;
    }

}

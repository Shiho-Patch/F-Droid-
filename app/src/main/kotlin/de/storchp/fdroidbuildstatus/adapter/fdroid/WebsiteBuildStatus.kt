package de.storchp.fdroidbuildstatus.adapter.fdroid;

import java.util.Date;
import java.util.List;

public class WebsiteBuildStatus {

    private List<String> commandLine;
    private long endTimestamp;
    private long startTimestamp;
    private Date lastModified;

    public long getEndTimestamp() {
        return endTimestamp;
    }

    public long getStartTimestamp() {
        return startTimestamp;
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

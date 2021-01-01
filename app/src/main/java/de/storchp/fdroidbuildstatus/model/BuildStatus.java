package de.storchp.fdroidbuildstatus.model;

import java.util.Date;
import java.util.List;

public class BuildStatus {

    private List<BuildItem> successfullBuilds;

    private Date endTimestamp;

    public List<BuildItem> getSuccessfullBuilds() {
        return successfullBuilds;
    }

    public void setSuccessfullBuilds(List<BuildItem> successfullBuilds) {
        this.successfullBuilds = successfullBuilds;
    }

    public Date getEndTimestamp() {
        return endTimestamp;
    }

    public void setEndTimestamp(Date endTimestamp) {
        this.endTimestamp = endTimestamp;
    }

}

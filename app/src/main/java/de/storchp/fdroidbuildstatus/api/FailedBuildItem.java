package de.storchp.fdroidbuildstatus.api;

import de.storchp.fdroidbuildstatus.model.BuildStatus;

public class FailedBuildItem extends BuildItem {

    public FailedBuildItem() {
        super();
        setStatus(BuildStatus.FAILED);
    }

}

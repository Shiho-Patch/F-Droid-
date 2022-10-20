package de.storchp.fdroidbuildstatus.fdroidapi;

import de.storchp.fdroidbuildstatus.model.BuildStatus;

public class FailedBuildItem extends BuildItem {

    public FailedBuildItem() {
        super();
        setStatus(BuildStatus.FAILED);
    }

    public FailedBuildItem(String id, String currentVersionCode) {
        this();
        setId(id);
        setCurrentVersionCode(currentVersionCode);
    }

}

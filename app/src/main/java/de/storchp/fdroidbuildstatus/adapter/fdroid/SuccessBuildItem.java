package de.storchp.fdroidbuildstatus.adapter.fdroid;

import de.storchp.fdroidbuildstatus.model.BuildStatus;

public class SuccessBuildItem extends BuildItem {

    public SuccessBuildItem() {
        super();
        setStatus(BuildStatus.SUCCESS);
    }

    public SuccessBuildItem(String id, String currentVersionCode) {
        this();
        setId(id);
        setCurrentVersionCode(currentVersionCode);
    }

}

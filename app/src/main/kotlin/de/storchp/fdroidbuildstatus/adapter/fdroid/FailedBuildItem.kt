package de.storchp.fdroidbuildstatus.adapter.fdroid;

import de.storchp.fdroidbuildstatus.model.BuildStatus;

public class FailedBuildItem extends BuildItem {

    public FailedBuildItem(String id, String versionCode) {
        super(id, versionCode, BuildStatus.FAILED);
    }

}

package de.storchp.fdroidbuildstatus.model;

import android.content.Context;
import android.text.TextUtils;

import de.storchp.fdroidbuildstatus.R;

public class SuccessBuildItem extends BuildItem {

    public SuccessBuildItem() {
        super();
        setStatus(BuildStatus.SUCCESS);
    }

}

package de.storchp.fdroidbuildstatus.model;

import android.content.Context;
import android.os.Parcel;

import de.storchp.fdroidbuildstatus.R;

public class SuccessBuildItem extends BuildItem {

    public SuccessBuildItem() {
        super();
        setStatus(BuildStatus.SUCCESS);
    }

    public String getFullVersion(final Context context) {
        return context.getString(R.string.success_build_version) + getCurrentVersionCode() + " (" + getCurrentVersion() + ")";
    }

}

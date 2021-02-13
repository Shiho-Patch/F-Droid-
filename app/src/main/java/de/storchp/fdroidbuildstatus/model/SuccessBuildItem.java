package de.storchp.fdroidbuildstatus.model;

import android.content.Context;
import android.text.TextUtils;

import de.storchp.fdroidbuildstatus.R;

public class SuccessBuildItem extends BuildItem {

    public SuccessBuildItem() {
        super();
        setStatus(BuildStatus.SUCCESS);
    }

    public String getFullVersion(final Context context) {
        return context.getString(R.string.success_build_version)
                + (TextUtils.isEmpty(getCurrentVersionCode()) ? context.getString(R.string.version_code_none) : getCurrentVersionCode())
                + (TextUtils.isEmpty(getCurrentVersion()) ? "" : " - " + getCurrentVersion());
    }

}

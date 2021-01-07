package de.storchp.fdroidbuildstatus.model;

import android.content.Context;
import android.os.Parcel;

import de.storchp.fdroidbuildstatus.R;

public class SuccessBuildItem extends BuildItem {

    public static final int BUILD_SUCCESS_ICON = R.drawable.ic_check_24px;

    @Override
    public int describeContents() {
        return 0;
    }

    public void writeToParcel(final Parcel out, final int flags) {
        super.writeToParcel(out, flags);
    }

    public static final Creator<SuccessBuildItem> CREATOR
            = new Creator<SuccessBuildItem>() {
        public SuccessBuildItem createFromParcel(final Parcel in) {
            return new SuccessBuildItem(in);
        }

        public SuccessBuildItem[] newArray(final int size) {
            return new SuccessBuildItem[size];
        }
    };

    public SuccessBuildItem() {
        super();
        setStatusIcon(BUILD_SUCCESS_ICON);
    }

    private SuccessBuildItem(final Parcel in) {
        super(in);
        setStatusIcon(BUILD_SUCCESS_ICON);
    }

    public String getFullVersion(final Context context) {
        return context.getString(R.string.success_build_version) + getCurrentVersionCode() + " (" + getCurrentVersion() + ")";
    }

}

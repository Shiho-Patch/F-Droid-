package de.storchp.fdroidbuildstatus.model;

import android.content.Context;
import android.os.Parcel;

import de.storchp.fdroidbuildstatus.R;

public class SuccessBuildItem extends BuildItem {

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
        setStatus(BuildStatus.SUCCESS);
    }

    private SuccessBuildItem(final Parcel in) {
        super(in);
        setStatus(BuildStatus.SUCCESS);
    }

    public String getFullVersion(final Context context) {
        return context.getString(R.string.success_build_version) + getCurrentVersionCode() + " (" + getCurrentVersion() + ")";
    }

}

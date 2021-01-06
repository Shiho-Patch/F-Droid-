package de.storchp.fdroidbuildstatus.model;

import android.os.Parcel;
import android.os.Parcelable;

import com.google.gson.annotations.SerializedName;

import de.storchp.fdroidbuildstatus.R;

public class BuildItem implements Parcelable {
    public static final int BUILD_SUCCESS_ICON = R.drawable.ic_check_24px;

    private String id;
    @SerializedName("AutoName") private String autoName = "";
    @SerializedName("CurrentVersion") private String currentVersion;
    @SerializedName("CurrentVersionCode") private String currentVersionCode;
    private int statusIcon = BUILD_SUCCESS_ICON;

    public String getAutoName() {
        return autoName;
    }

    public void setAutoName(String autoName) {
        this.autoName = autoName;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public void setCurrentVersion(String currentVersion) {
        this.currentVersion = currentVersion;
    }

    public String getCurrentVersion() {
        return this.currentVersion;
    }

    public void setCurrentVersionCode(String currentVersionCode) {
        this.currentVersionCode = currentVersionCode;
    }

    public String getCurrentVersionCode() {
        return currentVersionCode;
    }

    public String getFullVersion() {
        return currentVersionCode + (currentVersion != null ? " (" + currentVersion + ")" : "");
    }

    public int getStatusIcon() {
        return statusIcon;
    }

    public void setStatusIcon(int statusIcon) {
        this.statusIcon = statusIcon;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public void writeToParcel(Parcel out, int flags) {
        out.writeString(id);
        out.writeString(autoName);
        out.writeString(currentVersion);
        out.writeString(currentVersionCode);
    }

    public static final Parcelable.Creator<BuildItem> CREATOR
            = new Parcelable.Creator<BuildItem>() {
        public BuildItem createFromParcel(Parcel in) {
            return new BuildItem(in);
        }

        public BuildItem[] newArray(int size) {
            return new BuildItem[size];
        }
    };

    public BuildItem() {
        super();
    }

    protected BuildItem(Parcel in) {
        id = in.readString();
        autoName = in.readString();
        currentVersion = in.readString();
        currentVersionCode = in.readString();
    }

}

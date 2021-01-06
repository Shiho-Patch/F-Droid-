package de.storchp.fdroidbuildstatus.model;

import android.os.Parcel;
import android.os.Parcelable;

import com.google.gson.annotations.SerializedName;

import java.util.Map;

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

    public void setAutoName(final String autoName) {
        this.autoName = autoName;
    }

    public String getId() {
        return id;
    }

    public void setId(final String id) {
        this.id = id;
    }

    public void setCurrentVersion(final String currentVersion) {
        this.currentVersion = currentVersion;
    }

    public String getCurrentVersion() {
        return this.currentVersion;
    }

    public void setCurrentVersionCode(final String currentVersionCode) {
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

    public void setStatusIcon(final int statusIcon) {
        this.statusIcon = statusIcon;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public void writeToParcel(final Parcel out, final int flags) {
        out.writeString(id);
        out.writeString(autoName);
        out.writeString(currentVersion);
        out.writeString(currentVersionCode);
    }

    public static final Parcelable.Creator<BuildItem> CREATOR
            = new Parcelable.Creator<BuildItem>() {
        public BuildItem createFromParcel(final Parcel in) {
            return new BuildItem(in);
        }

        public BuildItem[] newArray(final int size) {
            return new BuildItem[size];
        }
    };

    public BuildItem() {
        super();
    }

    protected BuildItem(final Parcel in) {
        id = in.readString();
        autoName = in.readString();
        currentVersion = in.readString();
        currentVersionCode = in.readString();
    }

    public boolean isFavourite(final Map<String, App> apps) {
        return apps.containsKey(id) && apps.get(id).isFavourite();
    }

    public int getFavouriteIcon(final Map<String, App> apps) {
        return isFavourite(apps) ? R.drawable.ic_star_24px : R.drawable.ic_star_border_24px;
    }

}

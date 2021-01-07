package de.storchp.fdroidbuildstatus.model;

import android.content.Context;
import android.os.Parcel;
import android.os.Parcelable;

import com.google.gson.annotations.SerializedName;

import java.util.List;
import java.util.Map;

import de.storchp.fdroidbuildstatus.R;

public class BuildItem implements Parcelable {

    public static final int BUILD_UNKNWON_ICON = R.drawable.ic_questionmark_outline_24px;

    private String id;
    @SerializedName("AutoName") private String autoName;
    @SerializedName("Name") private String name;
    @SerializedName("CurrentVersion") private String currentVersion;
    @SerializedName("CurrentVersionCode") private String currentVersionCode;
    private int statusIcon = BUILD_UNKNWON_ICON;
    private boolean favourite = false;

    public BuildItem() {
        super();
    }

    protected BuildItem(final Parcel in) {
        id = in.readString();
        name = in.readString();
        currentVersion = in.readString();
        currentVersionCode = in.readString();
        favourite = in.readInt() == 1;
    }

    public BuildItem(final App app) {
        id = app.getId();
        name = app.getName();
        favourite = app.isFavourite();
    }

    public static BuildItem findById(final List<? extends BuildItem> buildItems, final String id) {
        for (final BuildItem item : buildItems) {
            if (item.getId().equals(id)) {
                return item;
            }
        }
        return null;
    }

    public static void merge(final List<? extends BuildItem> buildItems, final Map<String, App> apps) {
        for (final BuildItem item : buildItems) {
            item.merge(apps);
        }
    }

    public void merge(final Map<String, App> apps) {
        final App app = apps.get(getId());
        if (app != null) {
            setFavourite(app.isFavourite());

            // failed build items don't have a name
            if (getAppName().equals("")) {
                setName(app.getName());
            }
        }
    }

    private void setFavourite(final boolean favourite) {
        this.favourite = favourite;
    }

    public String getAutoName() {
        return autoName;
    }

    public void setAutoName(final String autoName) {
        this.autoName = autoName;
    }

    public String getAppName() {
        return name != null ? name : autoName != null ? autoName : "";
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

    public String getFullVersion(final Context context) {
        return context.getString(R.string.unknown_build_version);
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
        out.writeString(name);
        out.writeString(currentVersion);
        out.writeString(currentVersionCode);
        out.writeInt(favourite ? 1 : 0);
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

    public int getFavouriteIcon() {
        return isFavourite() ? R.drawable.ic_star_24px : R.drawable.ic_star_border_24px;
    }

    public boolean isFavourite() {
        return favourite;
    }

    public String getName() {
        return name;
    }

    public void setName(final String name) {
        this.name = name;
    }
}

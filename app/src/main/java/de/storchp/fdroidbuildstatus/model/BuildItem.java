package de.storchp.fdroidbuildstatus.model;

import android.content.Context;
import android.os.Parcel;
import android.os.Parcelable;

import com.google.gson.annotations.SerializedName;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;

import de.storchp.fdroidbuildstatus.R;

public class BuildItem implements Parcelable {

    protected String error;
    private String id;
    @SerializedName("AutoName") private String autoName;
    @SerializedName("Name") private String name;
    @SerializedName("CurrentVersion") private String currentVersion;
    @SerializedName("CurrentVersionCode") private String currentVersionCode;
    private BuildStatus status = BuildStatus.UNKNOWN;
    private boolean favourite = false;
    private BuildRunType buildRunType = BuildRunType.NONE;

    public BuildItem() {
        super();
    }

    protected BuildItem(final Parcel in) {
        id = in.readString();
        name = in.readString();
        currentVersion = in.readString();
        currentVersionCode = in.readString();
        favourite = in.readInt() == 1;
        error = in.readString();
    }

    public BuildItem(final App app) {
        id = app.getId();
        name = app.getName();
        favourite = app.isFavourite();
    }

    public static BuildItem findById(final Collection<? extends BuildItem> buildItems, final String id) {
        for (final BuildItem item : buildItems) {
            if (item.getId().equals(id)) {
                return item;
            }
        }
        return null;
    }

    public static void merge(final Collection<? extends BuildItem> buildItems, final Map<String, App> apps) {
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

    public void setFavourite(final boolean favourite) {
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

    public BuildStatus getStatus() {
        return status;
    }

    public void setStatus(final BuildStatus status) {
        this.status = status;
    }

    public void setError(final String error) {
        this.error = error;
    }

    public String getError() {
        return error;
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

    public BuildRunType getBuildRunType() {
        return buildRunType;
    }

    public void setBuildRunType(final BuildRunType buildRunType) {
        this.buildRunType = buildRunType;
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

    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof BuildItem)) return false;
        final BuildItem buildItem = (BuildItem) o;
        return id != null && buildItem.id != null && id.equals(buildItem.id) &&
                currentVersionCode != null && buildItem.currentVersionCode != null && currentVersionCode.equals(buildItem.currentVersionCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, currentVersionCode);
    }

}

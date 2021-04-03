package de.storchp.fdroidbuildstatus.model;

import android.content.Context;
import android.net.Uri;
import android.text.TextUtils;

import com.google.gson.annotations.SerializedName;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;

import de.storchp.fdroidbuildstatus.R;

public class BuildItem {

    public static final String FDROIDDATA_BLOB_URI = "https://gitlab.com/fdroid/fdroiddata/-/blob/";
    public static final String FDROID_PACKAGES_URI = "https://f-droid.org/packages/";

    protected String log;
    private String id;
    @SerializedName("AutoName") private String autoName;
    @SerializedName("Name") private String name;
    @SerializedName("CurrentVersion") private String currentVersion;
    @SerializedName("CurrentVersionCode") private String currentVersionCode;
    private BuildStatus status = BuildStatus.UNKNOWN;
    private boolean favourite = false;
    private BuildRunType buildRunType = BuildRunType.NONE;
    private String metadatapath;
    private String dataCommitId;
    @SerializedName("SourceCode") private String sourceCode;
    private boolean disabled = false;
    private boolean needsUpdate = false;

    public BuildItem() {
        super();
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
        if (!TextUtils.isEmpty(name)) {
            return name;
        }
        if (!TextUtils.isEmpty(autoName) && !autoName.equals("${appName}")) {
            return autoName;
        }
        final String nameFromSource = getNameFromSource();
        if (!TextUtils.isEmpty(nameFromSource)) {
            return nameFromSource;
        }
        return "";
    }

    private String getNameFromSource() {
        try {
            return Uri.parse(getSourceCode()).getLastPathSegment();
        } catch (final Exception ignored) {
        }
        return null;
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
        return context.getString(status.getVersionPrefixResId())
                + (TextUtils.isEmpty(getCurrentVersionCode()) ? "" : getCurrentVersionCode())
                + (TextUtils.isEmpty(getCurrentVersion()) ? "" : " - " + getCurrentVersion());
    }

    public BuildStatus getStatus() {
        return status;
    }

    public void setStatus(final BuildStatus status) {
        this.status = status;
    }

    public void setLog(final String log) {
        this.log = log;
    }

    public String getLog() {
        return log;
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

    public int getFavouriteIcon() {
        return isFavourite() ? R.drawable.ic_star_24px : R.drawable.ic_star_border_24px;
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof BuildItem)) return false;
        final BuildItem buildItem = (BuildItem) o;
        return Objects.equals(id, buildItem.id) &&
                Objects.equals(currentVersionCode, buildItem.currentVersionCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, currentVersionCode);
    }

    public void setDataCommitId(final String dataCommitId) {
        this.dataCommitId = dataCommitId;
    }

    public String getMetadatapath() {
        return metadatapath;
    }

    public void setMetadatapath(final String metadatapath) {
        this.metadatapath = metadatapath;
    }

    public String getMetadataUri() {
        String metadataUri = FDROIDDATA_BLOB_URI;
        if (dataCommitId == null) {
            metadataUri += "master";
        } else {
            metadataUri += dataCommitId;
        }
        if (metadatapath == null) {
            metadataUri += "/metadata/" + getId() + ".yml";
        } else {
            metadataUri += metadatapath;
        }
        return metadataUri;
    }

    public String getFdroidUri() {
        return FDROID_PACKAGES_URI + id;
    }

    public String getSourceCode() {
        return sourceCode;
    }

    public void setSourceCode(final String sourceCode) {
        this.sourceCode = sourceCode;
    }

    public void setDisabled(final boolean disabled) {
        this.disabled = disabled;
    }

    public boolean isDisabled() {
        return disabled;
    }

    public void setNeedsUpdate(final boolean needsUpdate) {
        this.needsUpdate = needsUpdate;
    }

    public boolean isNeedsUpdate() {
        return needsUpdate;
    }
}

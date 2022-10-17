package de.storchp.fdroidbuildstatus.model;

import android.text.TextUtils;

import java.util.HashSet;
import java.util.Set;

import de.storchp.fdroidbuildstatus.Constants;
import de.storchp.fdroidbuildstatus.R;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class App {

    @EqualsAndHashCode.Include
    String id;

    String name;
    boolean favourite;
    String sourceCode;
    boolean disabled;
    boolean needsUpdate;

    // contains all builds of an app, lazy loaded
    @Builder.Default
    Set<AppBuild> appBuilds = new HashSet<>();

    /**
     * Returns the name if given otherwise the id
     */
    public String getDisplayName() {
        if (TextUtils.isEmpty(name)) {
            return id;
        }
        return name;
    }

    public int getFavouriteIcon() {
        return isFavourite() ? R.drawable.ic_star_24px : R.drawable.ic_star_border_24px;
    }

    public String getFdroidUri() {
        return Constants.FDROID_PACKAGES_URI + getId();
    }

    public String getMetadataUri(MetadataLinkType metadataLinkType) {
        return metadataLinkType.getMetadataBaseUri() + "master/metadata/" + getId() + ".yml";
    }

}

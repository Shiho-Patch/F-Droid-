package de.storchp.fdroidbuildstatus.model;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import de.storchp.fdroidbuildstatus.R;
import de.storchp.fdroidbuildstatus.utils.FormatUtils;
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
        if (FormatUtils.isEmpty(name)) {
            return id;
        }
        return name;
    }

    public int getFavouriteIcon() {
        return isFavourite() ? R.drawable.ic_star_24px : R.drawable.ic_star_border_24px;
    }

    public String getFdroidUri() {
        return getFdroidUri(id);
    }

    public static String getFdroidUri(String id) {
        return "https://f-droid.org/packages/" + id;
    }

    public String getMetadataUri(MetadataLinkType metadataLinkType) {
        return metadataLinkType.getMetadataBaseUri() + "master/metadata/" + id + ".yml";
    }

    public Map<String, List<AppBuild>> getAppBuildsByVersionCodeAndStatus() {
        return appBuilds.stream()
                .collect(Collectors.groupingBy(AppBuild::getVersionCodeAndStatusKey));
    }

}

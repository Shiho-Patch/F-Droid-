package de.storchp.fdroidbuildstatus.model;

import de.storchp.fdroidbuildstatus.utils.FormatUtils;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class AppBuild implements Comparable<AppBuild> {

    String versionName;

    @EqualsAndHashCode.Include
    String versionCode;

    @Builder.Default
    BuildStatus status = BuildStatus.UNKNOWN;

    @EqualsAndHashCode.Include
    @Builder.Default
    BuildRunType buildRunType = BuildRunType.NONE;

    String dataCommitId;

    public String getFullVersion() {
        return FormatUtils.formatVersion(versionCode, versionName);
    }

    public String getMetadataUri(MetadataLinkType metadataLinkType, String id) {
        return metadataLinkType.getMetadataBaseUri() + (dataCommitId == null ? "master" : dataCommitId) + "/metadata/" + id + ".yml";
    }

    @Override
    public int compareTo(AppBuild o) {
        int buildRunTypeCompare = buildRunType.compareTo(o.getBuildRunType());
        if (buildRunTypeCompare != 0) {
            return buildRunTypeCompare;
        }

        return -Integer.compare(Integer.parseInt(versionCode), Integer.parseInt(o.getVersionCode()));
    }

    public String getVersionCodeAndStatusKey() {
        return versionCode + status.name();
    }

}

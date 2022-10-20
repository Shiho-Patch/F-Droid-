package de.storchp.fdroidbuildstatus.fdroidapi;

import java.util.ArrayList;
import java.util.List;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class PublishedVersions {

    String packageName;
    String suggestedVersionCode;
    @Builder.Default
    List<PublishedPackage> packages = new ArrayList<>();

    @Value
    @Builder
    public static class PublishedPackage {
        String versionName;
        String versionCode;
    }

}

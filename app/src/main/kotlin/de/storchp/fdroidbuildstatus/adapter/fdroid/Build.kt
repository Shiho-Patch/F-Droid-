package de.storchp.fdroidbuildstatus.adapter.fdroid;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Value;

@Value
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@JsonIgnoreProperties(ignoreUnknown = true)
public class Build {

    @EqualsAndHashCode.Include
    String versionCode;

    String versionName;

}

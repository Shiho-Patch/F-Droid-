package de.storchp.fdroidbuildstatus.api;

import static java.util.Comparator.comparing;
import static de.storchp.fdroidbuildstatus.utils.FormatUtils.getNameFromSource;

import android.text.TextUtils;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Metadata {

    @JsonProperty("SourceCode")
    private String sourceCode;

    @JsonProperty("AutoName")
    private String autoName;

    @JsonProperty("Name")
    private String name;

    @JsonProperty("Builds")
    private final Set<Build> builds = new HashSet<>();

    public Set<Build> getBuilds() {
        return builds;
    }

    public Optional<Build> getHighestVersion() {
        return builds.stream().max(comparing(Build::getVersionCodeAsLong));
    }

    public String getAppName() {
        if (!TextUtils.isEmpty(name)) {
            return name;
        }
        if (!TextUtils.isEmpty(autoName) && !autoName.startsWith("${")) {
            return autoName;
        }
        return getNameFromSource(sourceCode);
    }

    public String getSourceCode() {
        return sourceCode;
    }
}

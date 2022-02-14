package de.storchp.fdroidbuildstatus.api;

import static java.util.Comparator.comparing;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

@JsonIgnoreProperties(ignoreUnknown=true)
public class Metadata {

    @JsonProperty("Builds")
    private final Set<Build> builds = new HashSet<>();

    public Set<Build> getBuilds() {
        return builds;
    }

    public Optional<Build> getHighestVersion() {
        return builds.stream().max(comparing(Build::getVersionCodeAsLong));
    }
}

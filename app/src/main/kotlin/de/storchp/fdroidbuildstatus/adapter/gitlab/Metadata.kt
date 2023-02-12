package de.storchp.fdroidbuildstatus.adapter.gitlab;

import static java.util.Comparator.comparing;
import static de.storchp.fdroidbuildstatus.utils.FormatUtils.getNameFromSource;

import android.text.TextUtils;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class Metadata {

    @JsonProperty("SourceCode")
    String sourceCode;

    @JsonProperty("AutoName")
    String autoName;

    @JsonProperty("Name")
    String name;

    @JsonProperty("Builds")
    @Builder.Default
    Set<Build> builds = new HashSet<>();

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

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @EqualsAndHashCode(onlyExplicitlyIncluded = true)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Build {

        @EqualsAndHashCode.Include
        String versionCode;

        String versionName;

        public long getVersionCodeAsLong() {
            try {
                return Long.parseLong(versionCode);
            } catch (Exception ignored) {
                // ignore
            }
            return -1;
        }
    }

}

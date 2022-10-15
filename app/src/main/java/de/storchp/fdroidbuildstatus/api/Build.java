package de.storchp.fdroidbuildstatus.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@JsonIgnoreProperties(ignoreUnknown = true)
public class Build {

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

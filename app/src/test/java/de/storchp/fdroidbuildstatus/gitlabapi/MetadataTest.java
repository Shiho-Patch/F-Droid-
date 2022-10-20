package de.storchp.fdroidbuildstatus.gitlabapi;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import java.util.Set;

import de.storchp.fdroidbuildstatus.gitlabapi.Metadata;

public class MetadataTest {

    @Test
    public void testHighestMetadataVersionCode() {
        var metadata = Metadata.builder()
                .builds(Set.of(
                        Metadata.Build.builder()
                                .versionCode("9")
                                .versionName("1.2.3")
                                .build(),
                        Metadata.Build.builder()
                                .versionCode("11")
                                .versionName("1.3.1")
                                .build()
                ))
                .build();
        assertThat(metadata.getHighestVersion()).isPresent();
        assertThat(metadata.getHighestVersion().get().getVersionCode()).isEqualTo("11");
    }

}
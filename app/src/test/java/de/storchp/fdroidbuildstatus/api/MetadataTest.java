package de.storchp.fdroidbuildstatus.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import java.util.Set;

public class MetadataTest {

    @Test
    public void testHighestMetadataVersionCode() {
        var metadata = Metadata.builder()
                .builds(Set.of(
                        Build.builder()
                                .versionCode("9")
                                .versionName("1.2.3")
                                .build(),
                        Build.builder()
                                .versionCode("11")
                                .versionName("1.3.1")
                                .build()
                ))
                .build();
        assertThat(metadata.getHighestVersion()).isPresent();
        assertThat(metadata.getHighestVersion().get().getVersionCode()).isEqualTo("11");
    }

}
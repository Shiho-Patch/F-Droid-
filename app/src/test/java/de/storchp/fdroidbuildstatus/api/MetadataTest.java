package de.storchp.fdroidbuildstatus.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

public class MetadataTest {

    @Test
    public void testHighestMetadataVersionCode() {
        var metadata = new Metadata();
        metadata.getBuilds().add(new Build("9", "1.2.3"));
        metadata.getBuilds().add(new Build("11", "1.3.1"));
        assertThat(metadata.getHighestVersion()).isPresent();
        assertThat(metadata.getHighestVersion().get().getVersionCode()).isEqualTo("11");
    }

}
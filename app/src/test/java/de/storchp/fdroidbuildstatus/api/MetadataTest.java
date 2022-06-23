package de.storchp.fdroidbuildstatus.api;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MetadataTest {

    @Test
    public void testHighestMetadataVersionCode() {
        var metadata = new Metadata();
        metadata.getBuilds().add(new Build("9", "1.2.3"));
        metadata.getBuilds().add(new Build("11", "1.3.1"));
        assertTrue(metadata.getHighestVersion().isPresent());
        assertEquals("11", metadata.getHighestVersion().get().getVersionCode());
    }

}
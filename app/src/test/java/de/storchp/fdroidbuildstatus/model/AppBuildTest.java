package de.storchp.fdroidbuildstatus.model;

import static org.junit.Assert.*;

import org.junit.Test;

public class AppBuildTest {

    @Test
    public void getMetadataUriMasterNoMetadataPath() {
        final AppBuild appBuild = new AppBuild();
        assertEquals("https://gitlab.com/fdroid/fdroiddata/-/blob/master/metadata/com.example.app-id.yml", appBuild.getMetadataUri(MetadataLinkType.GITLAB, "com.example.app-id"));
    }

    @Test
    public void getMetadataUriMasterNoMetadataPathRawYaml() {
        final AppBuild appBuild = new AppBuild();
        assertEquals("https://gitlab.com/fdroid/fdroiddata/-/raw/master/metadata/com.example.app-id.yml", appBuild.getMetadataUri(MetadataLinkType.YAML, "com.example.app-id"));
    }

    @Test
    public void getMetadataUriCommitIdNoMetadataPath() {
        final AppBuild appBuild = new AppBuild();
        appBuild.setDataCommitId("commitId");
        assertEquals("https://gitlab.com/fdroid/fdroiddata/-/blob/commitId/metadata/com.example.app-id.yml", appBuild.getMetadataUri(MetadataLinkType.GITLAB, "com.example.app-id"));
    }

    @Test
    public void getMetadataUriMasterWithMetadataPath() {
        final AppBuild appBuild = new AppBuild();
        appBuild.setMetadatapath("/metadataPath.yml");
        assertEquals("https://gitlab.com/fdroid/fdroiddata/-/blob/master/metadataPath.yml", appBuild.getMetadataUri(MetadataLinkType.GITLAB, "com.example.app-id"));
    }

}
package de.storchp.fdroidbuildstatus.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

public class AppBuildTest {

    @Test
    public void getFullVersion() {
        var appBuild = AppBuild.builder()
                .status(BuildStatus.SUCCESS)
                .versionName("1.2.3")
                .versionCode("123")
                .build();
        assertThat(appBuild.getFullVersion()).isEqualTo("123 - 1.2.3");
    }

    @Test
    public void getFullVersionWithoutVersionName() {
        var appBuild = AppBuild.builder()
                .status(BuildStatus.SUCCESS)
                .versionCode("123")
                .build();
        assertThat(appBuild.getFullVersion()).isEqualTo("123");
    }

    @Test
    public void getMetadataUriMasterNoMetadataPath() {
        var appBuild = AppBuild.builder().build();
        assertThat(appBuild.getMetadataUri(MetadataLinkType.GITLAB, "com.example.app-id")).isEqualTo("https://gitlab.com/fdroid/fdroiddata/-/blob/master/metadata/com.example.app-id.yml");
    }

    @Test
    public void getMetadataUriMasterNoMetadataPathRawYaml() {
        var appBuild = AppBuild.builder().build();
        assertThat(appBuild.getMetadataUri(MetadataLinkType.YAML, "com.example.app-id")).isEqualTo("https://gitlab.com/fdroid/fdroiddata/-/raw/master/metadata/com.example.app-id.yml");
    }

    @Test
    public void getMetadataUriCommitIdNoMetadataPath() {
        var appBuild = AppBuild.builder()
                .dataCommitId("commitId")
                .build();
        assertThat(appBuild.getMetadataUri(MetadataLinkType.GITLAB, "com.example.app-id")).isEqualTo("https://gitlab.com/fdroid/fdroiddata/-/blob/commitId/metadata/com.example.app-id.yml");
    }

    @Test
    public void getMetadataUriMasterWithMetadataPath() {
        var appBuild = AppBuild.builder()
                .metadatapath("/metadataPath.yml")
                .build();
        assertThat(appBuild.getMetadataUri(MetadataLinkType.GITLAB, "com.example.app-id")).isEqualTo("https://gitlab.com/fdroid/fdroiddata/-/blob/master/metadataPath.yml");
    }

}
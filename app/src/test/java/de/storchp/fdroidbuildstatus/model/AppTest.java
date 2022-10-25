package de.storchp.fdroidbuildstatus.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import de.storchp.fdroidbuildstatus.R;

class AppTest {

    @Test
    void getDisplayNameWithIdAndName() {
        var app = App.builder()
                .id("some.id")
                .name("Some Name")
                .build();

        assertThat(app.getDisplayName()).isEqualTo("Some Name");
    }

    @Test
    void getDisplayNameWithIdAndNoName() {
        var app = App.builder()
                .id("some.id")
                .build();

        assertThat(app.getDisplayName()).isEqualTo("some.id");
    }

    @Test
    void getFavouriteIconForFavoriteApp() {
        var app = App.builder()
                .favourite(true)
                .build();

        assertThat(app.getFavouriteIcon()).isEqualTo(R.drawable.ic_star_24px);
    }

    @Test
    void getFavouriteIconForNonFavoriteApp() {
        var app = App.builder()
                .favourite(false)
                .build();

        assertThat(app.getFavouriteIcon()).isEqualTo(R.drawable.ic_star_border_24px);
    }

    @Test
    void getFdroidUri() {
        var app = App.builder()
                .id("some.id")
                .build();

        assertThat(app.getFdroidUri()).isEqualTo("https://f-droid.org/packages/some.id");
    }

    @Test
    void getMetadataUri() {
        var app = App.builder()
                .id("some.id")
                .build();

        assertThat(app.getMetadataUri(MetadataLinkType.YAML)).isEqualTo("https://gitlab.com/fdroid/fdroiddata/-/raw/master/metadata/some.id.yml");
    }

    @Test
    void getAppBuildsByVersionCodeAndStatus() {
        var build1SuccessRunning = AppBuild.builder().versionCode("1").status(BuildStatus.SUCCESS).buildRunType(BuildRunType.RUNNING).build();
        var build1SuccessFinished = AppBuild.builder().versionCode("1").status(BuildStatus.SUCCESS).buildRunType(BuildRunType.FINISHED).build();
        var build2SuccessRunning = AppBuild.builder().versionCode("2").status(BuildStatus.SUCCESS).buildRunType(BuildRunType.RUNNING).build();
        var build2FailedFinished = AppBuild.builder().versionCode("2").status(BuildStatus.FAILED).buildRunType(BuildRunType.FINISHED).build();
        var build3SuccessRunning = AppBuild.builder().versionCode("3").status(BuildStatus.SUCCESS).buildRunType(BuildRunType.RUNNING).build();
        var app = App.builder()
                .id("some.id")
                .appBuilds(Set.of(
                        build1SuccessRunning,
                        build1SuccessFinished,
                        build2SuccessRunning,
                        build2FailedFinished,
                        build3SuccessRunning
                ))
                .build();

        Map<String, List<AppBuild>> result = app.getAppBuildsByVersionCodeAndStatus();

        assertThat(result.get("1SUCCESS")).containsExactlyInAnyOrder(build1SuccessRunning, build1SuccessFinished);
        assertThat(result.get("2SUCCESS")).containsExactlyInAnyOrder(build2SuccessRunning);
        assertThat(result.get("2FAILED")).containsExactlyInAnyOrder(build2FailedFinished);
        assertThat(result.get("3SUCCESS")).containsExactlyInAnyOrder(build3SuccessRunning);
    }

}
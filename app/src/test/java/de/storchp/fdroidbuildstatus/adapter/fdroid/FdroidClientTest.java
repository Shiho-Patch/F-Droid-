package de.storchp.fdroidbuildstatus.adapter.fdroid;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static java.util.concurrent.TimeUnit.SECONDS;
import static de.storchp.fdroidbuildstatus.adapter.ApiResponse.Status.NOT_FOUND;
import static de.storchp.fdroidbuildstatus.utils.TestUtils.fromFile;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import de.storchp.fdroidbuildstatus.adapter.ApiResponse;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;

class FdroidClientTest {

    private MockWebServer server;
    private FdroidClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        var baseUrl = server.url("/");
        client = new FdroidClient(baseUrl.toString());
    }

    @AfterEach
    void teardown() throws Exception {
        server.shutdown();
    }

    @Test
    void getFinishedBuildRun() throws Exception {
        server.enqueue(new MockResponse().setBody(fromFile("build.json")));
        var response = new AtomicReference<ApiResponse<FdroidBuildRun>>();

        client.getFinishedBuildRun(response::set);
        await().atMost(1, SECONDS).until(() -> response.get() != null);

        assertThat(server.takeRequest().getPath()).isEqualTo("/repo/status/build.json");
        var buildRun = response.get().value();
        assertThat(buildRun).isNotNull();
        assertThat(buildRun.getStartTimestamp()).isEqualTo(1665726365000L);
        assertThat(buildRun.getEndTimestamp()).isEqualTo(1665833139602L);
        assertThat(buildRun.getSubcommand()).isEqualTo("build");
        assertThat(buildRun.getFdroiddata().getCommitId()).isEqualTo("c9a65de6896e0f9320187a2aa1ead680bcc0f4c6");
        assertThat(buildRun.getAllBuilds()).containsExactlyInAnyOrder(
                new FailedBuildItem("org.epstudios.epmobile", "76"),
                new FailedBuildItem("org.btcmap", "22"),
                new SuccessBuildIdItem("org.epstudios.epmobile", "77"),
                new SuccessBuildIdItem("org.btcmap", "17"));
    }

    @Test
    void getRunningBuildRunWithEmptyBuild() throws Exception {
        server.enqueue(new MockResponse().setBody(fromFile("running_build_empty.json")));
        var response = new AtomicReference<ApiResponse<FdroidBuildRun>>();

        client.getRunningBuildRun(response::set);
        await().atMost(1, SECONDS).until(() -> response.get() != null);

        assertThat(server.takeRequest().getPath()).isEqualTo("/repo/status/running.json");
        var buildRun = response.get().value();
        assertThat(buildRun.getStartTimestamp()).isEqualTo(1665901087000L);
        assertThat(buildRun.getEndTimestamp()).isEqualTo(0L);
        assertThat(buildRun.getSubcommand()).isEqualTo("build");
        assertThat(buildRun.getFdroiddata().getCommitId()).isEqualTo("74a44c1596872bb898ae0f1fb865776006616dd3");
        assertThat(buildRun.getFailedBuildItems()).isEmpty();
        assertThat(buildRun.getSuccessfulBuildIds()).isEmpty();
        assertThat(buildRun.getAllBuilds()).isEmpty();
    }

    @Test
    void getRunningBuildRunWithDeployCommand() throws Exception {
        server.enqueue(new MockResponse().setBody(fromFile("running_deploy.json")));
        var response = new AtomicReference<ApiResponse<FdroidBuildRun>>();

        client.getRunningBuildRun(response::set);
        await().atMost(1, SECONDS).until(() -> response.get() != null);

        assertThat(server.takeRequest().getPath()).isEqualTo("/repo/status/running.json");
        var buildRun = response.get().value();
        assertThat(buildRun).isNotNull();
        assertThat(buildRun.getStartTimestamp()).isEqualTo(1665894966000L);
        assertThat(buildRun.getEndTimestamp()).isEqualTo(1665895914221L);
        assertThat(buildRun.getSubcommand()).isEqualTo("deploy");
        assertThat(buildRun.getFdroiddata().getCommitId()).isEqualTo("49c4a127bb64e8f22ec35dc7b6006586e6a25786");
        assertThat(buildRun.getFailedBuildItems()).isEmpty();
        assertThat(buildRun.getSuccessfulBuildIds()).isEmpty();
        assertThat(buildRun.getAllBuilds()).isEmpty();
    }

    @Test
    void getRunningBuildRunWithUpdateCommand() throws Exception {
        server.enqueue(new MockResponse().setBody(fromFile("running_update.json")));
        var response = new AtomicReference<ApiResponse<FdroidBuildRun>>();

        client.getRunningBuildRun(response::set);
        await().atMost(1, SECONDS).until(() -> response.get() != null);

        assertThat(server.takeRequest().getPath()).isEqualTo("/repo/status/running.json");
        var buildRun = response.get().value();
        assertThat(buildRun).isNotNull();
        assertThat(buildRun.getStartTimestamp()).isEqualTo(1664958843000L);
        assertThat(buildRun.getEndTimestamp()).isEqualTo(1664979743515L);
        assertThat(buildRun.getSubcommand()).isEqualTo("update");
        assertThat(buildRun.getFdroiddata().getCommitId()).isEqualTo("5af8169594303c3c9ca30b672ee12d5b3933250a");
        assertThat(buildRun.getAllBuilds()).containsExactlyInAnyOrder(
                new FailedBuildItem("com.espruino.gadgetbridge.banglejs", "216"),
                new FailedBuildItem("com.standardnotes", "3000518"));
        assertThat(buildRun.getSuccessfulBuildIds()).isEmpty();
        assertThat(buildRun.getAllBuilds()).hasSize(2);
    }

    @Test
    void getUpdate() throws Exception {
        server.enqueue(new MockResponse().setBody(fromFile("update.json")));
        var response = new AtomicReference<ApiResponse<Update>>();

        client.getUpdate(response::set);
        await().atMost(1, SECONDS).until(() -> response.get() != null);

        assertThat(server.takeRequest().getPath()).isEqualTo("/repo/status/update.json");
        var update = response.get().value();
        assertThat(update).isNotNull();
        assertThat(update.getNeedsUpdate()).containsExactlyInAnyOrder("wb.receiptspro", "xyz.zedler.patrick.grocy");
        assertThat(update.getDisabled()).containsExactlyInAnyOrder("me.lucky.catcher", "me.lucky.reactor");
    }

    @Test
    void getWebsiteBuildStatus() throws Exception {
        server.enqueue(new MockResponse().setBody(fromFile("deploy-to-f-droid.org.json")));
        var response = new AtomicReference<ApiResponse<WebsiteBuildStatus>>();

        client.getWebsiteBuildStatus(response::set);
        await().atMost(1, SECONDS).until(() -> response.get() != null);

        assertThat(server.takeRequest().getPath()).isEqualTo("/repo/status/deploy-to-f-droid.org.json");
        var websiteBuildStatus = response.get().value();
        assertThat(websiteBuildStatus).isNotNull();
        assertThat(websiteBuildStatus.getStartTimestamp()).isEqualTo(1671715726000L);
        assertThat(websiteBuildStatus.getEndTimestamp()).isEqualTo(1671663330000L);
        assertThat(websiteBuildStatus.getCommandLine()).containsExactly("/home/fdroid/deploy-to-f-droid.org");
    }

    @Test
    void getRunningWebsiteBuildStatus() throws Exception {
        server.enqueue(new MockResponse().setBody(fromFile("running_deploy-to-f-droid.org.json")));
        var response = new AtomicReference<ApiResponse<FdroidBuildRun>>();

        client.getRunningBuildRun(response::set);
        await().atMost(1, SECONDS).until(() -> response.get() != null);

        assertThat(server.takeRequest().getPath()).isEqualTo("/repo/status/running.json");
        var websiteBuildStatus = response.get().value();
        assertThat(websiteBuildStatus).isNotNull();
        assertThat(websiteBuildStatus.getStartTimestamp()).isEqualTo(1671638773L);
        assertThat(websiteBuildStatus.getEndTimestamp()).isEqualTo(0L);
        assertThat(websiteBuildStatus.getSubcommand()).isEqualTo("website");
        assertThat(websiteBuildStatus.getCommandLine()).containsExactly("/home/fdroid/deploy-to-f-droid.org");
    }

    @Test
    void getIndex() throws Exception {
        server.enqueue(new MockResponse().setBody(fromFile("index-v1.jar")));
        var response = new AtomicReference<ApiResponse<Index>>();

        client.getIndex(response::set);
        await().atMost(1, SECONDS).until(() -> response.get() != null);

        var index = response.get().value();
        assertThat(server.takeRequest().getPath()).isEqualTo("/repo/index-v1.jar");
        assertThat(index).isNotNull();
        assertThat(index.getApps()).contains(
                Index.App.builder()
                        .packageName("de.storchp.fdroidbuildstatus.nightly")
                        .sourceCode("https://codeberg.org/pstorch/F-Droid_Build_Status")
                        .localized(Map.of(
                                "de", Index.LocalizedName.builder().build(),
                                "en-US", Index.LocalizedName.builder().name("F-Droid Build Status (Nightly)").build(),
                                "fr", Index.LocalizedName.builder().build(),
                                "he", Index.LocalizedName.builder().build(),
                                "it", Index.LocalizedName.builder().build(),
                                "tr", Index.LocalizedName.builder().build(),
                                "zh-CN", Index.LocalizedName.builder().build()
                        ))
                        .build(),
                Index.App.builder()
                        .packageName("de.bahnhoefe.deutschlands.bahnhofsfotos.nightly")
                        .sourceCode("https://github.com/RailwayStations/RSAndroidApp")
                        .localized(Map.of(
                                "de-DE", Index.LocalizedName.builder().build(),
                                "en-US", Index.LocalizedName.builder().name("Railway station photos (Nightly)").build()
                        ))
                        .build());
    }

    @Test
    void getBuildLog() throws Exception {
        server.enqueue(new MockResponse().setBody(fromFile("de.storchp.fdroidbuildstatus_36.log.gz")).setHeader("content-encoding", "gzip"));
        var response = new AtomicReference<ApiResponse<Reader>>();

        client.getBuildLog("de.storchp.fdroidbuildstatus", "36", response::set);
        await().atMost(1, SECONDS).until(() -> response.get() != null);

        assertThat(server.takeRequest().getPath()).isEqualTo("/repo/de.storchp.fdroidbuildstatus_36.log.gz");
        var body = response.get().value();
        var reader = new BufferedReader(body);
        assertThat(reader.lines()).hasSize(179);
    }

    @Test
    void getBuildLogNotFound() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(404));
        var response = new AtomicReference<ApiResponse<Reader>>();

        client.getBuildLog("de.storchp.fdroidbuildstatus", "36", response::set);
        await().atMost(1, SECONDS).until(() -> response.get() != null);

        assertThat(server.takeRequest().getPath()).isEqualTo("/repo/de.storchp.fdroidbuildstatus_36.log.gz");
        assertThat(response.get().status()).isEqualTo(NOT_FOUND);
        assertThat(response.get().value()).isNull();
    }

    @Test
    void getPublishedVersions() throws Exception {
        server.enqueue(new MockResponse().setBody(fromFile("published_versions.json")));
        var response = new AtomicReference<ApiResponse<PublishedVersions>>();

        client.getPublishedVersions("de.bahnhoefe.deutschlands.bahnhofsfotos", response::set);
        await().atMost(1, SECONDS).until(() -> response.get() != null);

        assertThat(server.takeRequest().getPath()).isEqualTo("/api/v1/packages/de.bahnhoefe.deutschlands.bahnhofsfotos");
        var publishedVersions = response.get().value();
        assertThat(publishedVersions).isNotNull();
        assertThat(publishedVersions.getPackageName()).isEqualTo("de.bahnhoefe.deutschlands.bahnhofsfotos");
        assertThat(publishedVersions.getSuggestedVersionCode()).isEqualTo("67");
        assertThat(publishedVersions.getPackages()).containsExactlyInAnyOrder(
                PublishedVersions.PublishedPackage.builder()
                        .versionName("13.4.0")
                        .versionCode("67")
                        .build(),
                PublishedVersions.PublishedPackage.builder()
                        .versionName("13.3.0")
                        .versionCode("66")
                        .build(),
                PublishedVersions.PublishedPackage.builder()
                        .versionName("13.2.0")
                        .versionCode("65")
                        .build()
        );
    }

    @Test
    void getPublishedVersionsNotFound() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(404));
        var response = new AtomicReference<ApiResponse<PublishedVersions>>();

        client.getPublishedVersions("de.bahnhoefe.deutschlands.bahnhofsfotos", response::set);
        await().atMost(1, SECONDS).until(() -> response.get() != null);

        assertThat(server.takeRequest().getPath()).isEqualTo("/api/v1/packages/de.bahnhoefe.deutschlands.bahnhofsfotos");
        assertThat(response.get().status()).isEqualTo(NOT_FOUND);
        assertThat(response.get().value()).isNull();
    }

}
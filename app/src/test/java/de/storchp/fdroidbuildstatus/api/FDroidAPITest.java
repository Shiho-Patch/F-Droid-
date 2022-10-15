package de.storchp.fdroidbuildstatus.api;

import static org.assertj.core.api.Assertions.assertThat;
import static de.storchp.fdroidbuildstatus.utils.TestUtils.fromFile;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;

class FDroidAPITest {

    private MockWebServer server;
    private FDroidAPI client;

    @BeforeEach
    void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        var baseUrl = server.url("/");
        client = FDroidAPI.create(baseUrl.toString());
    }

    @AfterEach
    void teardown() throws Exception {
        server.shutdown();
    }

    @Test
    void getFinishedBuildRun() throws Exception {
        server.enqueue(new MockResponse().setBody(fromFile("build.json")));

        var response = client.getFinishedBuildRun().execute();

        assertThat(server.takeRequest().getPath()).isEqualTo("/repo/status/build.json");
        FDroidBuildRun buildRun = response.body();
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
        assertThat(buildRun.findVersionFor("org.epstudios.epmobile", "77")).isEqualTo("1.2");
        assertThat(buildRun.findVersionFor("org.btcmap", "17")).isEqualTo("0.1.0");
    }

    @Test
    void getRunningBuildRun() {
        // TODO
    }

    @Test
    void getUpdate() {
        // TODO
    }

    @Test
    void getBuildLog() {
        // TODO
    }

    @Test
    void getPublishedVersions() {
        // TODO
    }

}
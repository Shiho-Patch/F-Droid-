package de.storchp.fdroidbuildstatus.gitlabapi;

import static org.assertj.core.api.Assertions.assertThat;
import static de.storchp.fdroidbuildstatus.utils.TestUtils.fromFile;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Set;

import de.storchp.fdroidbuildstatus.gitlabapi.GitlabAPI;
import de.storchp.fdroidbuildstatus.gitlabapi.Metadata;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;

class GitlabAPITest {

    private MockWebServer server;
    private GitlabAPI client;

    @BeforeEach
    void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        var baseUrl = server.url("/");
        client = GitlabAPI.create(baseUrl.toString());
    }

    @AfterEach
    void teardown() throws Exception {
        server.shutdown();
    }

    @Test
    void getFdroidDataMetadata() throws Exception {
        server.enqueue(new MockResponse().setBody(fromFile("my.app.id.yml")));

        var response = client.getFdroidDataMetadata("my.app.id").execute();

        assertThat(server.takeRequest().getPath()).isEqualTo("/fdroid/fdroiddata/-/raw/master/metadata/my.app.id.yml");
        assertThat(response.body()).isNotNull();
        assertThat(response.body()).isEqualTo(Metadata.builder()
                .autoName("My App")
                .sourceCode("https://example.com/maxmuster/MyApp")
                .builds(Set.of(
                                Metadata.Build.builder()
                                        .versionCode("1")
                                        .versionName("1.0")
                                        .build(),
                                Metadata.Build.builder()
                                        .versionCode("2")
                                        .versionName("1.1")
                                        .build()
                        )
                )
                .build());
    }

}
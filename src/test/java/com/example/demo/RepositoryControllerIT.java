package com.example.demo;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.apache.commons.lang3.time.StopWatch;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RepositoryControllerIT {

    private static WireMockServer wireMock;

    @LocalServerPort
    int port;

    @BeforeAll
    static void startWireMock() {
        wireMock = new WireMockServer(0);
        wireMock.start();
        configureFor("localhost", wireMock.port());
    }

    @AfterAll
    static void stopWireMock() {
        if (wireMock != null) wireMock.stop();
    }

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("github.base-url", () -> "http://localhost:" + wireMock.port());
    }

    @Test
    void shouldFetchBranchesInParallel_andMakeExactly3GithubRequests_andTakeAbout2to3Seconds() throws Exception {
        // 1) GitHub: list repos (3 repo: 2 non-fork, 1 fork) - delay 1s
        wireMock.stubFor(get(urlEqualTo("/users/john/repos"))
            .willReturn(aResponse()
                .withStatus(200)
                .withFixedDelay(1000)
                .withHeader("Content-Type", "application/json")
                .withBody("""
                    [
                      { "name": "repo-1", "fork": false, "owner": { "login": "john" } },
                      { "name": "repo-2", "fork": false, "owner": { "login": "john" } },
                      { "name": "repo-3", "fork": true,  "owner": { "login": "john" } }
                    ]
                """)));

        // 2) GitHub: branches for repo-1 - delay 1s (3 branches)
        wireMock.stubFor(get(urlEqualTo("/repos/john/repo-1/branches"))
            .willReturn(aResponse()
                .withStatus(200)
                .withFixedDelay(1000)
                .withHeader("Content-Type", "application/json")
                .withBody("""
                    [
                      { "name": "main", "commit": { "sha": "111" } },
                      { "name": "dev",  "commit": { "sha": "222" } },
                      { "name": "test", "commit": { "sha": "333" } }
                    ]
                """)));

        // 3) GitHub: branches for repo-2 - delay 1s (3 branches)
        wireMock.stubFor(get(urlEqualTo("/repos/john/repo-2/branches"))
            .willReturn(aResponse()
                .withStatus(200)
                .withFixedDelay(1000)
                .withHeader("Content-Type", "application/json")
                .withBody("""
                    [
                      { "name": "main", "commit": { "sha": "aaa" } },
                      { "name": "dev",  "commit": { "sha": "bbb" } },
                      { "name": "test", "commit": { "sha": "ccc" } }
                    ]
                """)));

        StopWatch sw = StopWatch.createStarted();
        HttpResponse<String> response = httpGet("http://localhost:" + port + "/users/john/repositories");
        sw.stop();

        assertThat(response.statusCode()).isEqualTo(200);

        // fork repo-3 must be absent
        assertThat(response.body()).contains("\"repositoryName\":\"repo-1\"");
        assertThat(response.body()).contains("\"repositoryName\":\"repo-2\"");
        assertThat(response.body()).doesNotContain("\"repositoryName\":\"repo-3\"");

        // branches included
        assertThat(response.body()).contains("\"name\":\"main\"");
        assertThat(response.body()).contains("\"lastCommitSha\":\"111\"");
        assertThat(response.body()).contains("\"lastCommitSha\":\"aaa\"");

        // total github calls: 1 (repos) + 2 (branches) = 3
        verify(3, getRequestedFor(urlMatching(".*")));

        long ms = sw.getTime();
        assertThat(ms).isBetween(2000L, 3000L);
    }

    @Test
    void shouldReturn404InRequiredFormatWhenUserNotFound() throws Exception {
        wireMock.stubFor(get(urlEqualTo("/users/ghost/repos"))
            .willReturn(aResponse()
                .withStatus(404)
                .withFixedDelay(1000)
                .withHeader("Content-Type", "text/plain")
                .withBody("Not Found")));

        HttpResponse<String> response = httpGet("http://localhost:" + port + "/users/ghost/repositories");

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.body()).isEqualTo("{\"status\":404,\"message\":\"Not Found\"}");

        // only 1 call in this case
        verify(1, getRequestedFor(urlEqualTo("/users/ghost/repos")));
    }

    private HttpResponse<String> httpGet(String url) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest req = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .GET()
            .build();
        return client.send(req, HttpResponse.BodyHandlers.ofString());
    }
}

package com.example.demo;

import com.github.tomakehurst.wiremock.WireMockServer;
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
    void shouldReturnNonForkReposWithBranches() throws Exception {
        // GitHub: list repos
        wireMock.stubFor(get(urlEqualTo("/users/john/repos"))
            .willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("""
                    [
                      { "name": "forked-repo", "fork": true,  "owner": { "login": "john" } },
                      { "name": "real-repo",   "fork": false, "owner": { "login": "john" } }
                    ]
                """)));

        // GitHub: branches for non-fork repo
        wireMock.stubFor(get(urlEqualTo("/repos/john/real-repo/branches"))
            .willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("""
                    [
                      { "name": "main", "commit": { "sha": "aaa111" } },
                      { "name": "dev",  "commit": { "sha": "bbb222" } }
                    ]
                """)));

        HttpResponse<String> response = httpGet("http://localhost:" + port + "/users/john/repositories");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"repositoryName\":\"real-repo\"");
        assertThat(response.body()).contains("\"ownerLogin\":\"john\"");
        assertThat(response.body()).contains("\"name\":\"main\"");
        assertThat(response.body()).contains("\"lastCommitSha\":\"aaa111\"");
        assertThat(response.body()).doesNotContain("forked-repo");
    }

    @Test
    void shouldReturn404InRequiredFormatWhenUserNotFound() throws Exception {
        wireMock.stubFor(get(urlEqualTo("/users/ghost/repos"))
            .willReturn(aResponse()
                .withStatus(404)
                .withHeader("Content-Type", "text/plain")
                .withBody("Not Found")));

        HttpResponse<String> response = httpGet("http://localhost:" + port + "/users/ghost/repositories");

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.body()).isEqualTo("{\"status\":404,\"message\":\"Not Found\"}");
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

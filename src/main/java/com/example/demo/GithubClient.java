package com.example.demo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;

@Component
class GithubClient {

    private final RestClient restClient;

    GithubClient(
        RestClient.Builder builder,
        @Value("${github.base-url}") String baseUrl
    ) {
        this.restClient = builder
            .baseUrl(baseUrl)
            .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
            .defaultHeader(HttpHeaders.USER_AGENT, "spring-boot-restclient")
            .build();
    }

    List<GithubRepo> getUserRepos(String username) {
        try {
            return restClient.get()
                .uri("/users/{username}/repos", username)
                .retrieve()
                .body(new ParameterizedTypeReference<List<GithubRepo>>() {});
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                // minimalnie: stały komunikat, zgodny z akceptacją
                throw new GithubUserNotFoundException("Not Found");
            }
            throw ex;
        }
    }

    List<GithubBranch> getBranches(String owner, String repo) {
        return restClient.get()
            .uri("/repos/{owner}/{repo}/branches", owner, repo)
            .retrieve()
            .body(new ParameterizedTypeReference<List<GithubBranch>>() {});
    }
}

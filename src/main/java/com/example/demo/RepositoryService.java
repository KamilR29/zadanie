package com.example.demo;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
class RepositoryService {

    private final GithubClient githubClient;

    RepositoryService(GithubClient githubClient) {
        this.githubClient = githubClient;
    }

    List<RepositoryResponse> listUserRepositories(String username) {
        List<GithubRepo> repos = githubClient.getUserRepos(username);

        List<GithubRepo> nonForkRepos = repos.stream()
            .filter(r -> !r.fork())
            .toList();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {

            List<CompletableFuture<RepositoryResponse>> futures = nonForkRepos.stream()
                .map(repo -> CompletableFuture.supplyAsync(() -> {
                    String ownerLogin = repo.owner().login();

                    List<BranchResponse> branches = githubClient.getBranches(ownerLogin, repo.name()).stream()
                        .map(b -> new BranchResponse(b.name(), b.commit().sha()))
                        .toList();

                    return new RepositoryResponse(repo.name(), ownerLogin, branches);
                }, executor))
                .toList();

            return futures.stream()
                .map(CompletableFuture::join)
                .toList();
        }
    }
}

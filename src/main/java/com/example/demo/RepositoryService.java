package com.example.demo;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
class RepositoryService {

    private final GithubClient githubClient;

    RepositoryService(GithubClient githubClient) {
        this.githubClient = githubClient;
    }

    List<RepositoryResponse> listUserRepositories(String username) {
        List<GithubRepo> repos = githubClient.getUserRepos(username);

        return repos.stream()
            .filter(repo -> !repo.fork())
            .map(repo -> {
                String ownerLogin = repo.owner().login();

                List<BranchResponse> branches = githubClient.getBranches(ownerLogin, repo.name()).stream()
                    .map(branch -> new BranchResponse(branch.name(), branch.commit().sha()))
                    .toList();

                return new RepositoryResponse(repo.name(), ownerLogin, branches);
            })
            .toList();
    }
}

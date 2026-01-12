package com.example.demo;

import java.util.List;

record RepositoryResponse(String repositoryName, String ownerLogin, List<BranchResponse> branches) {}
record BranchResponse(String name, String lastCommitSha) {}
record ErrorResponse(int status, String message) {}

record GithubOwner(String login) {}

record GithubRepo(String name, boolean fork, GithubOwner owner) {}

record GithubCommit(String sha) {}

record GithubBranch(String name, GithubCommit commit) {}
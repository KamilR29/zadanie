package com.example.demo;

class GithubUserNotFoundException extends RuntimeException {
    GithubUserNotFoundException(String message) {
        super(message);
    }
}

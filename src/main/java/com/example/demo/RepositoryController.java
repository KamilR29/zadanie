package com.example.demo;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/users")
public class RepositoryController {

    private final RepositoryService service;

    public RepositoryController(RepositoryService service) {
        this.service = service;
    }

    @GetMapping("/{username}/repositories")
    public List<RepositoryResponse> listUserRepositories(@PathVariable String username) {
        return service.listUserRepositories(username);
    }
}

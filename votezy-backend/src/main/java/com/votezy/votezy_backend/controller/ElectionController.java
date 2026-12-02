package com.votezy.votezy_backend.controller;

import com.votezy.votezy_backend.service.ElectionService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/elections")
@CrossOrigin(origins = "https://votezy-voting-system.vercel.app")
public class ElectionController {

    private final ElectionService electionService;

    public ElectionController(ElectionService electionService) {
        this.electionService = electionService;
    }

    public record CreateRequest(String name) {}

    @GetMapping("/current")
    public ElectionService.Election current() {
        return electionService.current();
    }

    @PostMapping("/create")
    public ElectionService.Election create(
            @RequestBody CreateRequest request) {

        return electionService.create(request.name());
    }

    @PostMapping("/open")
    public ElectionService.Election open() {
        return electionService.open();
    }

    @PostMapping("/close")
    public ElectionService.Election close() {
        return electionService.close();
    }

    @GetMapping("/history")
    public List<ElectionService.Election> history() {
        return electionService.history();
    }
}
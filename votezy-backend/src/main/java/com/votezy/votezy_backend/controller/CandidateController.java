package com.votezy.votezy_backend.controller;

import com.votezy.votezy_backend.entity.Candidate;
import com.votezy.votezy_backend.repository.CandidateRepository;
import com.votezy.votezy_backend.repository.VoteRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;

@RestController
@RequestMapping("/api/candidates")
@CrossOrigin(origins = "https://votezy-voting-system.vercel.app")
public class CandidateController {

    private final CandidateRepository candidateRepository;
    private final VoteRepository voteRepository;

    public CandidateController(
            CandidateRepository candidateRepository,
            VoteRepository voteRepository) {

        this.candidateRepository = candidateRepository;
        this.voteRepository = voteRepository;
    }

    private void ensureVotingNotStarted() {
        if (voteRepository.count() > 0) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Candidates cannot be changed after voting has started."
            );
        }
    }

    private void validateCandidate(Candidate candidate) {
        if (candidate.getName() == null ||
            candidate.getName().isBlank() ||
            candidate.getParty() == null ||
            candidate.getParty().isBlank()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Candidate name and party are required."
            );
        }
    }

    @GetMapping
    public List<Candidate> getAllCandidates() {
        return candidateRepository.findAll();
    }

    @PostMapping("/add")
    public Candidate addCandidate(@RequestBody Candidate input) {
        ensureVotingNotStarted();
        validateCandidate(input);

        Candidate candidate = new Candidate();
        candidate.setName(input.getName().trim());
        candidate.setParty(input.getParty().trim());

        return candidateRepository.save(candidate);
    }

    @GetMapping("/{id}")
    public Candidate getCandidateById(@PathVariable Long id) {
        return candidateRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Candidate not found."
            ));
    }

    @PutMapping("/update/{id}")
    public Candidate updateCandidate(
            @PathVariable Long id,
            @RequestBody Candidate input) {

        ensureVotingNotStarted();
        validateCandidate(input);

        Candidate candidate = getCandidateById(id);

        candidate.setName(input.getName().trim());
        candidate.setParty(input.getParty().trim());

        return candidateRepository.save(candidate);
    }

    @DeleteMapping("/delete/{id}")
    public void deleteCandidate(@PathVariable Long id) {
        ensureVotingNotStarted();
        getCandidateById(id);

        candidateRepository.deleteById(id);
    }

    @GetMapping("/count")
    public Long getCount() {
        return candidateRepository.count();
    }
}
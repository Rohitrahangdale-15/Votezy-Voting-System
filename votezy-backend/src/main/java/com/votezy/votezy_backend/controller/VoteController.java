package com.votezy.votezy_backend.controller;

import com.votezy.votezy_backend.entity.Vote;
import com.votezy.votezy_backend.entity.Voter;
import com.votezy.votezy_backend.repository.VoteRepository;
import com.votezy.votezy_backend.repository.VoterRepository;
import com.votezy.votezy_backend.repository.CandidateRepository;

import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/votes")
@CrossOrigin(origins = "https://votezy-voting-system.vercel.app")
public class VoteController {

    private final VoteRepository voteRepository;
    private final VoterRepository voterRepository;
    private final CandidateRepository candidateRepository;

    public VoteController(
            VoteRepository voteRepository,
            VoterRepository voterRepository,
            CandidateRepository candidateRepository) {

        this.voteRepository = voteRepository;
        this.voterRepository = voterRepository;
        this.candidateRepository = candidateRepository;
    }

    public record VoteRequest(Long candidateId) {}

    @GetMapping
    public List<Vote> getAllVotes() {
        return voteRepository.findAll();
    }

    @PostMapping("/cast")
    public Map<String, String> castVote(
            @RequestBody VoteRequest request,
            Authentication authentication) {

        Voter voter = voterRepository
                .findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Voter account required"));

        Long voterId = voter.getId();
        Long candidateId = request.candidateId();

        if (candidateId == null ||
                !candidateRepository.existsById(candidateId)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid candidate ID");
        }

        if (voteRepository.existsByVoterId(voterId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You have already voted");
        }

        Vote vote = new Vote();
        vote.setVoterId(voterId);
        vote.setCandidateId(candidateId);

        try {
            voteRepository.saveAndFlush(vote);
        } catch (DataIntegrityViolationException ex) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Vote could not be recorded");
        }

        return Map.of("message", "Vote cast successfully");
    }

    @GetMapping("/count")
    public Long getCount() {
        return voteRepository.count();
    }
}
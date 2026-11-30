package com.votezy.votezy_backend.controller;

import com.votezy.votezy_backend.entity.Vote;
import com.votezy.votezy_backend.repository.VoteRepository;
import com.votezy.votezy_backend.repository.VoterRepository;
import com.votezy.votezy_backend.repository.CandidateRepository;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.*;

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

    @GetMapping
    public List<Vote> getAllVotes() {
        return voteRepository.findAll();
    }

    @PostMapping("/cast")
    public Map<String, String> castVote(@RequestBody Vote vote) {

        if (vote.getVoterId() == null ||
                !voterRepository.existsById(vote.getVoterId())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid voter ID");
        }

        if (vote.getCandidateId() == null ||
                !candidateRepository.existsById(vote.getCandidateId())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid candidate ID");
        }

        if (voteRepository.existsByVoterId(vote.getVoterId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Voter has already cast a vote");
        }

        Vote newVote = new Vote();
        newVote.setVoterId(vote.getVoterId());
        newVote.setCandidateId(vote.getCandidateId());

        try {
            voteRepository.saveAndFlush(newVote);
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
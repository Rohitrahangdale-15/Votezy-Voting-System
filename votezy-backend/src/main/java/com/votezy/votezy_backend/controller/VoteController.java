package com.votezy.votezy_backend.controller;

import com.votezy.votezy_backend.entity.Vote;
import com.votezy.votezy_backend.entity.Voter;
import com.votezy.votezy_backend.repository.VoteRepository;
import com.votezy.votezy_backend.repository.VoterRepository;
import com.votezy.votezy_backend.repository.CandidateRepository;
import com.votezy.votezy_backend.service.ElectionService;

import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/votes")
@CrossOrigin(origins = "https://votezy-voting-system.vercel.app")
public class VoteController {

    private final VoteRepository voteRepository;
    private final VoterRepository voterRepository;
    private final CandidateRepository candidateRepository;
    private final ElectionService electionService;

    public VoteController(
            VoteRepository voteRepository,
            VoterRepository voterRepository,
            CandidateRepository candidateRepository,
            ElectionService electionService) {

        this.voteRepository = voteRepository;
        this.voterRepository = voterRepository;
        this.candidateRepository = candidateRepository;
        this.electionService = electionService;
    }

    public record VoteRequest(Long electionId, Long candidateId) {}

    public record Ballot(ElectionService.Election election,
        List<com.votezy.votezy_backend.entity.Candidate> candidates, boolean hasVoted) {}

    @GetMapping("/ballot/{id}")
    @Transactional
    public Ballot ballot(@PathVariable Long id) {
        var election = electionService.lockBallot(id);
        Long voterId = electionService.authenticatedOwnerId();
        return new Ballot(election,
            candidateRepository.findAllByElectionIdOrderByIdAsc(id),
            voteRepository.existsByElectionIdAndVoterId(id, voterId));
    }

    @GetMapping
    public List<Vote> getAllVotes() {

        return voteRepository.findAllByElectionId(
            electionService.current().id()
        );
    }

    @PostMapping("/cast")
    @Transactional
    public Map<String, String> castVote(
            @RequestBody VoteRequest request,
            Authentication authentication) {

        var election = electionService.lockBallot(request.electionId());

        if (!"OPEN".equals(election.status())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Voting is not open."
            );
        }

        Voter voter = voterRepository
            .findByEmailIgnoreCase(authentication.getName())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Voter account required."
            ));

        Long electionId = election.id();
        Long voterId = voter.getId();
        Long candidateId = request.candidateId();

        if (candidateId == null ||
            candidateRepository
                .findByIdAndElectionId(candidateId, electionId)
                .isEmpty()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid candidate for this election."
            );
        }

        if (voteRepository.existsByElectionIdAndVoterId(
                electionId, voterId)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "You have already voted in this election."
            );
        }

        Vote vote = new Vote();

        vote.setElectionId(electionId);
        vote.setVoterId(voterId);
        vote.setCandidateId(candidateId);

        try {
            voteRepository.saveAndFlush(vote);

        } catch (DataIntegrityViolationException ex) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Vote could not be recorded."
            );
        }

        return Map.of("message", "Vote cast successfully");
    }

    @GetMapping("/count")
    public Long getCount() {

        return voteRepository.countByElectionId(
            electionService.current().id()
        );
    }
}
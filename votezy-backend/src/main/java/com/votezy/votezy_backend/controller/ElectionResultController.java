package com.votezy.votezy_backend.controller;

import com.votezy.votezy_backend.dto.ElectionResultResponse;
import com.votezy.votezy_backend.dto.CandidateVoteResponse;
import com.votezy.votezy_backend.entity.Candidate;
import com.votezy.votezy_backend.repository.CandidateRepository;
import com.votezy.votezy_backend.repository.VoteRepository;
import com.votezy.votezy_backend.service.ElectionService;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/election-results")
@CrossOrigin(origins = "https://votezy-voting-system.vercel.app")
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class ElectionResultController {

    private final CandidateRepository candidateRepository;
    private final VoteRepository voteRepository;
    private final ElectionService electionService;

    public ElectionResultController(
            CandidateRepository candidateRepository,
            VoteRepository voteRepository,
            ElectionService electionService) {

        this.candidateRepository = candidateRepository;
        this.voteRepository = voteRepository;
        this.electionService = electionService;
    }

    public record ArchivedResult(
        ElectionService.Election election,
        long totalVotes,
        List<CandidateVoteResponse> candidates
    ) {}

    @PostMapping("/declare")
    public ElectionResultResponse declareWinner() {

        var election = electionService.current();

        if (!"CLOSED".equals(election.status())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Close the election before declaring results."
            );
        }

        List<Candidate> leaders = new ArrayList<>();

        long winnerVotes = 0;

        for (Candidate candidate :
                candidateRepository.findAllByElectionIdOrderByIdAsc(election.id())) {

            long votes = voteRepository.countByElectionIdAndCandidateId(
                election.id(), candidate.getId());

            if (votes > winnerVotes) {
                winnerVotes = votes;
                leaders.clear();
                leaders.add(candidate);
            } else if (votes == winnerVotes && votes > 0) {
                leaders.add(candidate);
            }
        }

        if (leaders.size() != 1) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "No unique winner. Election has no votes or is tied."
            );
        }

        Candidate winner = leaders.get(0);

        ElectionResultResponse response =
            new ElectionResultResponse();

        response.setElectionName(election.name());
        response.setWinnerId(winner.getId());
        response.setWinnerName(winner.getName());
        response.setWinnerParty(winner.getParty());
        response.setWinnerVotes(winnerVotes);
        response.setTotalVotes(
            voteRepository.countByElectionId(election.id()));

        return response;
    }

    @GetMapping("/history/{id}")
    public ArchivedResult getArchivedResult(@PathVariable Long id) {

        var election = electionService.history()
            .stream()
            .filter(item -> item.id().equals(id))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Archived election not found."
            ));

        List<CandidateVoteResponse> candidates =
            new ArrayList<>();

        for (Candidate candidate :
                candidateRepository.findAllByElectionIdOrderByIdAsc(id)) {

            candidates.add(new CandidateVoteResponse(
                candidate.getName(),
                candidate.getParty(),
                voteRepository.countByElectionIdAndCandidateId(
                    id, candidate.getId())
            ));
        }

        return new ArchivedResult(
            election,
            voteRepository.countByElectionId(id),
            candidates
        );
    }
}
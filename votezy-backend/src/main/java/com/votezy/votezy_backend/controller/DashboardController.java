package com.votezy.votezy_backend.controller;

import com.votezy.votezy_backend.dto.CandidateVoteResponse;
import com.votezy.votezy_backend.dto.VoteDistributionResponse;
import com.votezy.votezy_backend.dto.WinnerResponse;
import com.votezy.votezy_backend.entity.Candidate;
import com.votezy.votezy_backend.repository.CandidateRepository;
import com.votezy.votezy_backend.repository.VoteRepository;
import com.votezy.votezy_backend.service.ElectionService;

import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
@CrossOrigin(origins = "https://votezy-voting-system.vercel.app")
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class DashboardController {

    private final CandidateRepository candidateRepository;
    private final VoteRepository voteRepository;
    private final ElectionService electionService;

    public DashboardController(
            CandidateRepository candidateRepository,
            VoteRepository voteRepository,
            ElectionService electionService) {

        this.candidateRepository = candidateRepository;
        this.voteRepository = voteRepository;
        this.electionService = electionService;
    }

    @GetMapping("/vote-distribution")
    public List<VoteDistributionResponse> getVoteDistribution() {

        Long electionId = electionService.current().id();

        List<VoteDistributionResponse> response =
            new ArrayList<>();

        for (Candidate candidate :
                candidateRepository.findAllByElectionIdOrderByIdAsc(electionId)) {

            long votes = voteRepository.countByElectionIdAndCandidateId(
                electionId, candidate.getId());

            response.add(new VoteDistributionResponse(
                candidate.getName(), votes));
        }

        return response;
    }

    @GetMapping("/winner")
    public WinnerResponse getWinner() {

        Long electionId = electionService.current().id();

        List<Candidate> leaders = new ArrayList<>();

        long maxVotes = 0;

        for (Candidate candidate :
                candidateRepository.findAllByElectionIdOrderByIdAsc(electionId)) {

            long votes = voteRepository.countByElectionIdAndCandidateId(
                electionId, candidate.getId());

            if (votes > maxVotes) {
                maxVotes = votes;
                leaders.clear();
                leaders.add(candidate);
            } else if (votes == maxVotes && votes > 0) {
                leaders.add(candidate);
            }
        }

        if (leaders.isEmpty()) {
            return new WinnerResponse("", "", 0L);
        }

        if (leaders.size() > 1) {
            return new WinnerResponse(
                "Tie", "Multiple candidates", maxVotes);
        }

        Candidate leader = leaders.get(0);

        return new WinnerResponse(
            leader.getName(),
            leader.getParty(),
            maxVotes
        );
    }

    @GetMapping("/candidates")
    public List<CandidateVoteResponse> getCandidates() {

        Long electionId = electionService.current().id();

        List<CandidateVoteResponse> response = new ArrayList<>();

        for (Candidate candidate :
                candidateRepository.findAllByElectionIdOrderByIdAsc(electionId)) {

            long votes = voteRepository.countByElectionIdAndCandidateId(
                electionId, candidate.getId());

            response.add(new CandidateVoteResponse(
                candidate.getName(),
                candidate.getParty(),
                votes
            ));
        }

        return response;
    }
}
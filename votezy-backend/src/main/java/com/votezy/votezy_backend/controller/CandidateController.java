package com.votezy.votezy_backend.controller;

import com.votezy.votezy_backend.entity.Candidate;
import com.votezy.votezy_backend.repository.CandidateRepository;
import com.votezy.votezy_backend.service.ElectionService;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@RestController
@RequestMapping("/api/candidates")
@CrossOrigin(origins = "https://votezy-voting-system.vercel.app")
public class CandidateController {

    private final CandidateRepository candidateRepository;
    private final ElectionService electionService;

    public CandidateController(
            CandidateRepository candidateRepository,
            ElectionService electionService) {

        this.candidateRepository = candidateRepository;
        this.electionService = electionService;
    }

    private Long requireDraftElection() {

        var election = electionService.lockCurrent();

        if (!"DRAFT".equals(election.status())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Create a new draft election to change candidates."
            );
        }

        return election.id();
    }

    private void validateCandidate(Candidate candidate) {

        if (candidate.getName() == null ||
            candidate.getName().isBlank() ||
            candidate.getName().trim().length() > 150 ||
            candidate.getParty() == null ||
            candidate.getParty().isBlank() ||
            candidate.getParty().trim().length() > 150) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Enter a valid candidate name and party."
            );
        }
    }

    private Candidate findCandidate(Long id, Long electionId) {

        return candidateRepository
            .findByIdAndElectionId(id, electionId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Candidate not found in the current election."
            ));
    }

    @GetMapping
    public List<Candidate> getAllCandidates() {

        return candidateRepository
            .findAllByElectionIdOrderByIdAsc(
                electionService.current().id()
            );
    }

    @PostMapping("/add")
    @Transactional
    public Candidate addCandidate(@RequestBody Candidate input, @RequestParam Long expectedElectionId) {

        Long electionId = requireDraftElection();

        validateCandidate(input);

        if (!electionId.equals(expectedElectionId)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Election changed. Refresh the page."
            );
        }

        Candidate candidate = new Candidate();

        candidate.setElectionId(electionId);
        candidate.setName(input.getName().trim());
        candidate.setParty(input.getParty().trim());

        return candidateRepository.save(candidate);
    }

    @GetMapping("/{id}")
    public Candidate getCandidateById(@PathVariable Long id) {

        return findCandidate(id, electionService.current().id());
    }

    @PutMapping("/update/{id}")
    @Transactional
    public Candidate updateCandidate(
            @PathVariable Long id,
            @RequestBody Candidate input) {

        Long electionId = requireDraftElection();

        validateCandidate(input);

        Candidate candidate = findCandidate(id, electionId);

        candidate.setName(input.getName().trim());
        candidate.setParty(input.getParty().trim());

        return candidateRepository.save(candidate);
    }

    @DeleteMapping("/delete/{id}")
    @Transactional
    public void deleteCandidate(@PathVariable Long id) {

        Long electionId = requireDraftElection();

        Candidate candidate = findCandidate(id, electionId);

        candidateRepository.delete(candidate);
    }

    @GetMapping("/count")
    public Long getCount() {

        return candidateRepository.countByElectionId(
            electionService.current().id()
        );
    }
}
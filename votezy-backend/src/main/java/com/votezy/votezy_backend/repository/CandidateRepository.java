package com.votezy.votezy_backend.repository;

import com.votezy.votezy_backend.entity.Candidate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CandidateRepository
        extends JpaRepository<Candidate, Long> {

    List<Candidate> findAllByElectionIdOrderByIdAsc(
            Long electionId);

    Optional<Candidate> findByIdAndElectionId(
            Long id, Long electionId);

    long countByElectionId(Long electionId);
}
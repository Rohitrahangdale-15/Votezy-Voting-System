package com.votezy.votezy_backend.repository;

import com.votezy.votezy_backend.entity.Vote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VoteRepository
        extends JpaRepository<Vote, Long> {

    boolean existsByVoterId(Long voterId);

    long countByCandidateId(Long candidateId);

    boolean existsByElectionIdAndVoterId(
            Long electionId, Long voterId);

    long countByElectionIdAndCandidateId(
            Long electionId, Long candidateId);

    long countByElectionId(Long electionId);

    List<Vote> findAllByElectionId(Long electionId);
}
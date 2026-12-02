package com.votezy.votezy_backend.repository;

import com.votezy.votezy_backend.entity.Voter;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface VoterRepository extends JpaRepository<Voter, Long> {

    Optional<Voter> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);
}

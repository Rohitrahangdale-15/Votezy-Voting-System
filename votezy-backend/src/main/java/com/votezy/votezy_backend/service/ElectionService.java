package com.votezy.votezy_backend.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class ElectionService {

    private final JdbcTemplate jdbc;

    public ElectionService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Election(
        Long id,
        String name,
        String status,
        OffsetDateTime createdAt,
        OffsetDateTime closedAt
    ) {}

    private Election findElection(Long id) {

        return jdbc.queryForObject(
            "SELECT * FROM public.elections WHERE id = ?",
            (rs, row) -> new Election(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("status"),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("closed_at", OffsetDateTime.class)
            ),
            id
        );
    }

    public Election current() {

        Long id = jdbc.queryForObject(
            "SELECT current_election_id FROM public.election_state WHERE id = 1",
            Long.class
        );

        return findElection(id);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Election lockCurrent() {

        Long id = jdbc.queryForObject(
            "SELECT current_election_id FROM public.election_state WHERE id = 1 FOR UPDATE",
            Long.class
        );

        return findElection(id);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Election lockCurrent(Long expectedElectionId) {
        Election election = lockCurrent();

        if (!election.id().equals(expectedElectionId)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Election changed. Refresh the page."
            );
        }

        return election;
    }

    @Transactional
    public Election create(String name, Long expectedElectionId) {

        Election previous = lockCurrent(expectedElectionId);

        if (!"CLOSED".equals(previous.status())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Close the current election first."
            );
        }

        if (name == null || name.isBlank() ||
            name.trim().length() > 150) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Enter a valid election name."
            );
        }

        Long id = jdbc.queryForObject(
            "INSERT INTO public.elections (name, status) VALUES (?, 'DRAFT') RETURNING id",
            Long.class,
            name.trim()
        );

        jdbc.update(
            "UPDATE public.election_state SET current_election_id = ? WHERE id = 1",
            id
        );

        return findElection(id);
    }

    @Transactional
    public Election open(Long expectedElectionId) {

        Election election = lockCurrent(expectedElectionId);

        if (!"DRAFT".equals(election.status())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Only draft elections can be opened."
            );
        }

        Long count = jdbc.queryForObject(
            "SELECT COUNT(*) FROM public.candidates WHERE election_id = ?",
            Long.class,
            election.id()
        );

        if (count == null || count < 2) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Add at least two candidates before opening voting."
            );
        }

        jdbc.update(
            "UPDATE public.elections SET status = 'OPEN' WHERE id = ?",
            election.id()
        );

        return findElection(election.id());
    }

    @Transactional
    public Election close(Long expectedElectionId) {

        Election election = lockCurrent(expectedElectionId);

        if (!"OPEN".equals(election.status())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Only open elections can be closed."
            );
        }

        jdbc.update(
            "UPDATE public.elections SET status = 'CLOSED', closed_at = NOW() WHERE id = ?",
            election.id()
        );

        return findElection(election.id());
    }

    public List<Election> history() {

        return jdbc.query(
            "SELECT * FROM public.elections WHERE status = 'CLOSED' ORDER BY id DESC",
            (rs, row) -> new Election(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("status"),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("closed_at", OffsetDateTime.class)
            )
        );
    }
}
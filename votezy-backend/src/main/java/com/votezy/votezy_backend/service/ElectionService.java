package com.votezy.votezy_backend.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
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

    // Derive ownership from the authenticated session, never from request data.
    public Long authenticatedOwnerId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Login required.");
        }
        return jdbc.query("SELECT id FROM public.voters WHERE LOWER(email) = LOWER(?)",
            (rs, row) -> rs.getLong("id"), auth.getName()).stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Account not found."));
    }

    private Long readOwnerId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            return authenticatedOwnerId();
        }
        // Guests see only the original public demonstration workspace.
        return jdbc.queryForObject("SELECT e.owner_id FROM public.election_state s " +
            "JOIN public.elections e ON e.id = s.current_election_id WHERE s.id = 1", Long.class);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void provision(Long ownerId) {
        Long id = jdbc.queryForObject("INSERT INTO public.elections (owner_id, name, status) " +
            "VALUES (?, 'My first election', 'DRAFT') RETURNING id", Long.class, ownerId);
        jdbc.update("INSERT INTO public.election_workspaces (owner_id, current_election_id) VALUES (?, ?)", ownerId, id);
    }

    public Election current() {
        Long id = jdbc.queryForObject("SELECT current_election_id FROM public.election_workspaces WHERE owner_id = ?",
            Long.class, readOwnerId());
        return findElection(id);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Election lockCurrent() {
        Long id = jdbc.queryForObject("SELECT current_election_id FROM public.election_workspaces WHERE owner_id = ? FOR UPDATE",
            Long.class, authenticatedOwnerId());
        return findElection(id);
    }

    public List<Election> openElections() {
        return jdbc.query("SELECT e.* FROM public.elections e JOIN public.election_workspaces w " +
            "ON w.current_election_id = e.id AND w.owner_id = e.owner_id WHERE e.status = 'OPEN' ORDER BY e.id DESC",
            (rs, row) -> new Election(rs.getLong("id"), rs.getString("name"), rs.getString("status"),
                rs.getObject("created_at", OffsetDateTime.class), rs.getObject("closed_at", OffsetDateTime.class)));
    }

    // Voting can cross workspaces; management cannot. Lock the ballot owner's
    // workspace, using the same lock as candidate and election changes.
    @Transactional(propagation = Propagation.MANDATORY)
    public Election lockBallot(Long electionId) {
        if (electionId == null || electionId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select an election.");
        }
        var ids = jdbc.query("SELECT current_election_id FROM public.election_workspaces " +
            "WHERE current_election_id = ? FOR UPDATE", (rs, row) -> rs.getLong(1), electionId);
        if (ids.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Election is no longer current. Refresh the ballot.");
        }
        Election election = findElection(electionId);
        if (!"OPEN".equals(election.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Voting is not open.");
        }
        return election;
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

        if (!"CLOSED".equals(previous.status()) && !"DRAFT".equals(previous.status())) {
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

        Long ownerId = authenticatedOwnerId();
        if ("DRAFT".equals(previous.status())) {
            jdbc.update("UPDATE public.elections SET name = ? WHERE id = ? AND owner_id = ?",
                name.trim(), previous.id(), ownerId);
            return findElection(previous.id());
        }
        Long id = jdbc.queryForObject(
            "INSERT INTO public.elections (owner_id, name, status) VALUES (?, ?, 'DRAFT') RETURNING id",
            Long.class, ownerId, name.trim());
        jdbc.update("UPDATE public.election_workspaces SET current_election_id = ? WHERE owner_id = ?",
            id, ownerId);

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
            "SELECT * FROM public.elections WHERE owner_id = ? AND status = 'CLOSED' ORDER BY id DESC",
            (rs, row) -> new Election(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("status"),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("closed_at", OffsetDateTime.class)
            ), authenticatedOwnerId()
        );
    }
}
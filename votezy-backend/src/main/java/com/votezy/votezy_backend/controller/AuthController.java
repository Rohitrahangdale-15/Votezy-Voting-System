package com.votezy.votezy_backend.controller;

import com.votezy.votezy_backend.entity.Voter;
import com.votezy.votezy_backend.repository.VoterRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Map;
import java.util.Locale;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "https://votezy-voting-system.vercel.app")
public class AuthController {

    private final VoterRepository voterRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(
            VoterRepository voterRepository,
            PasswordEncoder passwordEncoder) {

        this.voterRepository = voterRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public record RegisterRequest(
            String name,
            String email,
            String password) {}

    @PostMapping("/register")
    public ResponseEntity<?> register(
            @RequestBody RegisterRequest request) {

        if (request.name() == null ||
                request.email() == null ||
                request.password() == null) {

            return ResponseEntity.badRequest().body(
                Map.of("message", "All fields are required"));
        }

        String name = request.name().trim();
        String email = request.email().trim()
                .toLowerCase(Locale.ROOT);

        String password = request.password();

        if (name.isBlank() || name.length() > 100 ||
                email.length() > 254 ||
                !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

            return ResponseEntity.badRequest().body(
                Map.of("message", "Invalid name or email"));
        }

        if (password.length() < 12 ||
                password.getBytes(StandardCharsets.UTF_8).length > 72) {

            return ResponseEntity.badRequest().body(
                Map.of("message", "Password must have at least 12 characters and at most 72 UTF-8 bytes"));
        }

        if (voterRepository.existsByEmailIgnoreCase(email)) {

            return ResponseEntity.status(409).body(
                Map.of("message", "Email is already registered"));
        }

        Voter voter = new Voter();

        voter.setName(name);
        voter.setRole("VOTER");
        voter.setEmail(email);
        voter.setPasswordHash(
                passwordEncoder.encode(password));

        try {
            voterRepository.saveAndFlush(voter);
        } catch (DataIntegrityViolationException ex) {

            return ResponseEntity.status(409).body(
                Map.of("message", "Registration could not be completed"));
        }

        return ResponseEntity.status(201).body(
            Map.of("message", "Registration successful"));
    }
}
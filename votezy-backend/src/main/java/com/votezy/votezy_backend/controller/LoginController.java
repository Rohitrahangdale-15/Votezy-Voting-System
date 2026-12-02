package com.votezy.votezy_backend.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class LoginController {

    @GetMapping("/me")
    public Map<String, Object> currentUser(
            Authentication authentication) {

        boolean isAdmin = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                    authority.getAuthority().equals("ROLE_ADMIN"));

        return Map.of(
                "username", authentication.getName(),
                "role", isAdmin ? "ADMIN" : "VOTER"
        );
    }
}
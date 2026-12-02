package com.votezy.votezy_backend.config;

import com.votezy.votezy_backend.repository.VoterRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Locale;

@Configuration
public class UserAuthenticationConfig {

    @Bean
    public UserDetailsService userDetailsService(
            VoterRepository voterRepository,
            PasswordEncoder passwordEncoder,
            @Value("${spring.security.user.name}") String adminUsername,
            @Value("${spring.security.user.password}") String adminPassword) {

        String adminPasswordHash = passwordEncoder.encode(adminPassword);

        return username -> {

            if (adminUsername.equals(username)) {
                return User.withUsername(adminUsername)
                    .password(adminPasswordHash)
                    .roles("ADMIN")
                    .build();
            }

            String email = username.trim()
                    .toLowerCase(Locale.ROOT);

            return voterRepository.findByEmailIgnoreCase(email)
                    .filter(voter ->
                        voter.getPasswordHash() != null &&
                        !voter.getPasswordHash().isBlank())
                    .map(voter -> User
                        .withUsername(voter.getEmail())
                        .password(voter.getPasswordHash())
                        .roles("VOTER")
                        .build())
                    .orElseThrow(() ->
                        new UsernameNotFoundException(
                            "Invalid credentials"));
        };
    }
}
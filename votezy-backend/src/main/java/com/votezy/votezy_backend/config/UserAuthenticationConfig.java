package com.votezy.votezy_backend.config;

import com.votezy.votezy_backend.repository.VoterRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.*;

import java.util.Locale;

@Configuration
public class UserAuthenticationConfig {

    @Bean
    public UserDetailsService userDetailsService(
            VoterRepository voterRepository) {

        return username -> {

            String email = username.trim()
                .toLowerCase(Locale.ROOT);

            return voterRepository.findByEmailIgnoreCase(email)
                .filter(voter ->
                    voter.getPasswordHash() != null &&
                    !voter.getPasswordHash().isBlank())
                .map(voter -> User
                    .withUsername(voter.getEmail())
                    .password(voter.getPasswordHash())
                    .roles("ADMIN".equals(voter.getRole())
                        ? "ADMIN" : "VOTER")
                    .build())
                .orElseThrow(() ->
                    new UsernameNotFoundException(
                        "Invalid credentials"));
        };
    }
}
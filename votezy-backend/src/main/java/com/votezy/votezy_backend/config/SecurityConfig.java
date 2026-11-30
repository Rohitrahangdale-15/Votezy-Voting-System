package com.votezy.votezy_backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        CookieCsrfTokenRepository csrfRepository =
                new CookieCsrfTokenRepository();

        csrfRepository.setCookieCustomizer(cookie -> cookie
                .secure(true)
                .httpOnly(true)
                .sameSite("None")
                .path("/"));

        http
            .cors(Customizer.withDefaults())

            .csrf(csrf -> csrf
                .csrfTokenRepository(csrfRepository))

            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            .authorizeHttpRequests(auth -> auth

                .requestMatchers(HttpMethod.OPTIONS, "/**")
                .permitAll()

                .requestMatchers(HttpMethod.GET,
                    "/api/dashboard/winner",
                    "/api/dashboard/candidates",
                    "/api/dashboard/vote-distribution",
                    "/api/voters/count",
                    "/api/candidates/count",
                    "/api/votes/count",
                    "/api/candidates"
                ).permitAll()

                .anyRequest().hasRole("ADMIN")
            )

            .httpBasic(Customizer.withDefaults());

        return http.build();
    }
}
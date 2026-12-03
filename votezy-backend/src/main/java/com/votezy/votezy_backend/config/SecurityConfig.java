package com.votezy.votezy_backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

@Configuration
public class SecurityConfig {

    @Value("${votezy.cookies.secure:true}")
    private boolean secureCookies;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        CookieCsrfTokenRepository csrfRepository =
                new CookieCsrfTokenRepository();

        csrfRepository.setCookieCustomizer(cookie -> cookie
                .httpOnly(true)
                .secure(secureCookies)
                .sameSite("Lax")
                .path("/"));

        http
            .cors(Customizer.withDefaults())

            .csrf(csrf -> csrf
                .csrfTokenRepository(csrfRepository))

            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                .sessionFixation(fixation -> fixation.changeSessionId()))

            .requestCache(cache -> cache.disable())

            .authorizeHttpRequests(auth -> auth

                .requestMatchers(HttpMethod.OPTIONS, "/**")
                .permitAll()

                .requestMatchers(HttpMethod.GET,
                    "/",
                    "/*.html",
                    "/css/**",
                    "/js/**",
                    "/images/**",
                    "/assets/**",
                    "/*.css",
                    "/*.js",
                    "/favicon.ico",
                    "/api/csrf",
                    "/api/elections/current",
                    "/api/dashboard/summary",
                    "/api/dashboard/winner",
                    "/api/dashboard/candidates",
                    "/api/dashboard/vote-distribution",
                    "/api/voters/count",
                    "/api/candidates/count",
                    "/api/votes/count",
                    "/api/candidates"
                ).permitAll()

                .requestMatchers(HttpMethod.POST,
                    "/api/auth/register",
                    "/api/auth/login"
                ).permitAll()

                .requestMatchers(HttpMethod.GET,
                    "/api/auth/me", "/api/elections/open-list", "/api/elections/history",
                    "/api/election-results/history/*", "/api/votes/ballot/*", "/api/candidates/*"
                ).authenticated()

                .requestMatchers(HttpMethod.POST,
                    "/api/votes/cast", "/api/elections/create", "/api/elections/open",
                    "/api/elections/close", "/api/candidates/add", "/api/election-results/declare"
                ).authenticated()
                .requestMatchers(HttpMethod.PUT, "/api/candidates/update/*").authenticated()
                .requestMatchers(HttpMethod.DELETE, "/api/candidates/delete/*").authenticated()

                .requestMatchers(HttpMethod.GET, "/api/voters", "/api/votes").hasRole("ADMIN")
                .anyRequest().denyAll()
            )

            .formLogin(form -> form
                .loginPage("/login.html")
                .loginProcessingUrl("/api/auth/login")

                .successHandler((request, response, authentication) -> {
                    response.setStatus(200);
                    response.setContentType("application/json");
                    response.getWriter().write(
                        "{\"message\":\"Login successful\"}");
                })

                .failureHandler((request, response, exception) -> {
                    response.setStatus(401);
                    response.setContentType("application/json");
                    response.getWriter().write(
                        "{\"message\":\"Invalid credentials\"}");
                })
            )

            .logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID", "XSRF-TOKEN")
                .logoutSuccessHandler((request, response, authentication) -> {
                    response.setStatus(200);
                    response.setContentType("application/json");
                    response.getWriter().write(
                        "{\"message\":\"Logout successful\"}");
                })
            )

            .exceptionHandling(errors -> errors
                .authenticationEntryPoint((request, response, exception) -> {
                    response.setStatus(401);
                    response.setContentType("application/json");
                    response.getWriter().write(
                        "{\"message\":\"Login required\"}");
                })

                .accessDeniedHandler((request, response, exception) -> {
                    response.setStatus(403);
                    response.setContentType("application/json");
                    response.getWriter().write(
                        "{\"message\":\"Access denied\"}");
                })
            );

        return http.build();
    }
}
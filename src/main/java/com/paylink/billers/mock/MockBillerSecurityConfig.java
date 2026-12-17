package com.paylink.billers.mock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * The fake billers stand in for outside companies, so their URLs need no
 * PayLink login and no CSRF token (other systems call them, not browsers).
 * Applies to /mock/** only; every other URL keeps the team's rules.
 */
@Configuration
public class MockBillerSecurityConfig {

    @Bean
    @Order(2)
    public SecurityFilterChain mockBillerSecurityFilterChain(HttpSecurity http) throws Exception {

        http
            .securityMatcher("/mock/**")
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());

        return http.build();
    }
}

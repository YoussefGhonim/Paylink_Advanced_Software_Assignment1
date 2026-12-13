package com.paylink.billers.api;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Callback URLs are called by billers, not by logged-in people, so they
 * need no login and no CSRF token. They are protected by the signature
 * check in the controller instead.
 */
@Configuration
public class CallbackSecurityConfig {

    @Bean
    @Order(4)
    public SecurityFilterChain callbackSecurityFilterChain(HttpSecurity http) throws Exception {

        http
            .securityMatcher("/api/callbacks/**")
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());

        return http.build();
    }
}

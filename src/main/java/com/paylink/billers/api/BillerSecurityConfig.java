package com.paylink.billers.api;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

/**
 * Security rules for Member 3's endpoints only (securityMatcher), with the
 * same session, CSRF and login settings as the team's other endpoints.
 */
@Configuration
public class BillerSecurityConfig {

    @Bean
    @Order(3)
    public SecurityFilterChain billerSecurityFilterChain(HttpSecurity http) throws Exception {

        http
            .securityMatcher("/api/billers/**", "/api/admin/billers/**", "/api/admin/services/**")
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .csrf(csrf -> csrf.csrfTokenRepository(new CookieCsrfTokenRepository()))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET, "/api/billers").hasAnyRole("CUSTOMER", "AGENT")
                .requestMatchers(HttpMethod.POST, "/api/billers/inquiry").hasAnyRole("CUSTOMER", "AGENT")
                .requestMatchers("/api/admin/billers/**", "/api/admin/services/**").hasRole("ADMIN")
                .anyRequest().denyAll()
            )
            .httpBasic(Customizer.withDefaults());

        return http.build();
    }
}

package com.paylink.reconciliation.api;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

/** Security rules for Member 4's reconciliation endpoints only. */
@Configuration
public class ReconciliationSecurityConfig {

    @Bean
    @Order(6)
    public SecurityFilterChain reconciliationSecurityFilterChain(HttpSecurity http) throws Exception {

        http
            .securityMatcher("/api/support/reconciliation/**")
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .csrf(csrf -> csrf.csrfTokenRepository(new CookieCsrfTokenRepository()))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST, "/api/support/reconciliation/**").hasAnyRole("SUPPORT", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/support/reconciliation/**")
                    .hasAnyRole("SUPPORT", "ADMIN", "FINANCE")
                .anyRequest().denyAll()
            )
            .httpBasic(Customizer.withDefaults());

        return http.build();
    }
}

package com.paylink.payments.infrastructure;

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
 * Security rules for Member 2's endpoints only (securityMatcher), so
 * Member 1's SecurityConfig does not need to change. Same session, CSRF
 * and login settings as Member 1's configuration.
 */
@Configuration
public class PaymentSecurityConfig {

    @Bean
    @Order(1)
    public SecurityFilterChain paymentSecurityFilterChain(
            HttpSecurity http) throws Exception {

        http
            .securityMatcher(
                "/api/payments/**",
                "/api/support/payments/**",
                "/api/admin/fee-rules/**",
                "/api/admin/promotions/**",
                "/api/admin/settings/**"
            )
            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )
            .csrf(csrf ->
                csrf.csrfTokenRepository(
                    new CookieCsrfTokenRepository()
                )
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/payments",
                    "/api/payments/quote"
                ).hasAnyRole("CUSTOMER", "AGENT")
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/payments",
                    "/api/payments/*"
                ).hasRole("CUSTOMER")
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/support/payments/*"
                ).hasRole("SUPPORT")
                .requestMatchers(
                    "/api/admin/fee-rules/**",
                    "/api/admin/promotions/**",
                    "/api/admin/settings/**"
                ).hasRole("ADMIN")
                .anyRequest().denyAll()
            )
            .httpBasic(Customizer.withDefaults());

        return http.build();
    }
}

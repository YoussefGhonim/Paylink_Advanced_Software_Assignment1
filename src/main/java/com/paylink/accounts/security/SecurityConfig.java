package com.paylink.accounts.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;

import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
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
                    "/health",
                    "/api/health",
                    "/actuator/health"
                ).permitAll()

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/csrf"
                ).permitAll()

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/accounts/register"
                ).permitAll()

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/accounts/*/verify"
                ).hasRole("ADMIN")

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/accounts/*/block",
                    "/api/accounts/*/unblock"
                ).hasRole("SUPPORT")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/wallet/balance",
                    "/api/wallet/history"
                ).hasRole("CUSTOMER")

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/wallet/top-up/card"
                ).hasRole("CUSTOMER")

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/wallet/top-up/cash"
                ).hasRole("AGENT")

                .anyRequest().denyAll()
            )

            .httpBasic(Customizer.withDefaults());

        return http.build();
    }
}

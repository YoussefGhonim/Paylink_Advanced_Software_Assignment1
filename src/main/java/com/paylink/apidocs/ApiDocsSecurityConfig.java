package com.paylink.apidocs;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * The API documentation pages are public and read only (GET). The endpoints they describe
 * keep their own security: trying a call from Swagger UI still needs a login.
 */
@Configuration
public class ApiDocsSecurityConfig {

    @Bean
    @Order(7)
    public SecurityFilterChain apiDocsSecurityFilterChain(HttpSecurity http) throws Exception {

        http
            .securityMatcher("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html")
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET, "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html")
                    .permitAll()
                .anyRequest().denyAll()
            );

        return http.build();
    }
}

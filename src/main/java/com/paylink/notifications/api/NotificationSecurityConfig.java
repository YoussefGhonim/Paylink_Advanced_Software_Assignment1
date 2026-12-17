package com.paylink.notifications.api;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

/** Security rules for Member 4's notification endpoints only, same style as the team's chains. */
@Configuration
public class NotificationSecurityConfig {

    @Bean
    @Order(5)
    public SecurityFilterChain notificationSecurityFilterChain(HttpSecurity http) throws Exception {

        http
            .securityMatcher("/api/admin/notification-providers/**", "/api/support/notifications/**")
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .csrf(csrf -> csrf.csrfTokenRepository(new CookieCsrfTokenRepository()))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/admin/notification-providers/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/support/notifications/**").hasAnyRole("SUPPORT", "ADMIN")
                .anyRequest().denyAll()
            )
            .httpBasic(Customizer.withDefaults());

        return http.build();
    }
}

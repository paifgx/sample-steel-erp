package de.hkm.steelerp.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Sicherheitskonfiguration fuer die REST-API.
 *
 * Schuetzt die Endpunkte per HTTP Basic Auth (intern durch
 * LDAP-Anbindung an das HKM Active Directory).
 *
 * Oeffnet die Actuator-Health-Endpunkte fuer das Monitoring
 * ohne Authentifizierung.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * HTTP-Sicherheitsregeln:
     * - /actuator/health und /actuator/info: frei zugaenglich (Monitoring)
     * - /api/v1/**: Basic Auth erforderlich
     * - CSRF deaktiviert (REST-API, kein Browser-Formular)
     * - Stateless Sessions (kein Server-Side-State)
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                .requestMatchers("/api/v1/**").authenticated()
                .anyRequest().denyAll()
            )
            .httpBasic(basic -> {});

        return http.build();
    }
}

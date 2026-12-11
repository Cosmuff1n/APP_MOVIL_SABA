package com.example.saba.maintenance.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import jakarta.servlet.DispatcherType;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/parking/*/maintenances", "/api/parking/*/maintenances/*")
                        .hasAnyRole("ADMIN", "PARKING_LEADER", "MAINTENANCE_TEAM")
                        .requestMatchers(HttpMethod.POST, "/api/parking/*/maintenances", "/api/parking/*/maintenances/*/cancel")
                        .hasAnyRole("ADMIN", "PARKING_LEADER")
                        .requestMatchers(HttpMethod.PUT, "/api/parking/*/maintenances/*")
                        .hasAnyRole("ADMIN", "PARKING_LEADER")
                        .requestMatchers(HttpMethod.POST, "/api/parking/*/maintenances/*/start", "/api/parking/*/maintenances/*/complete")
                        .hasAnyRole("ADMIN", "PARKING_LEADER", "MAINTENANCE_TEAM")
                        .requestMatchers(HttpMethod.DELETE, "/api/parking/*/maintenances/*").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(resource -> resource.jwt(jwt ->
                        jwt.jwtAuthenticationConverter(cognitoAuthenticationConverter())))
                .build();
    }

    @Bean
    JwtAuthenticationConverter cognitoAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new CognitoRoleConverter());
        return converter;
    }

    @Bean
    JwtDecoder jwtDecoder(
            @Value("${saba.security.cognito.issuer-uri:}") String issuerUri,
            @Value("${saba.security.cognito.client-id:}") String clientId) {
        // Sin configuración NO existe modo anónimo o de prueba inseguro.
        // Arranca el servidor para diagnóstico, pero todas las solicitudes protegidas
        // seguirán rechazándose hasta configurar un User Pool real.
        if (issuerUri == null || issuerUri.isBlank()
                || clientId == null || clientId.isBlank()) {
            return token -> {
                throw new BadJwtException(
                        "Configure COGNITO_ISSUER_URI y COGNITO_APP_CLIENT_ID antes de consumir endpoints protegidos");
            };
        }
        String issuer = issuerUri.replaceAll("/+$", "");
        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withJwkSetUri(issuer + "/.well-known/jwks.json").build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer),
                new CognitoAccessTokenValidator(clientId)));
        return decoder;
    }
}

package com.example.saba.bff.config;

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
                        .requestMatchers(HttpMethod.GET, "/api/parking/*/services", "/api/parking/*/services/*")
                        .hasAnyRole("ADMIN", "PARKING_LEADER", "MAINTENANCE_TEAM")
                        .requestMatchers(HttpMethod.POST, "/api/parking/*/services").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/parking/*/services/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/parking/*/services/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/parking", "/api/parking/*")
                        .hasAnyRole("CUSTOMER", "ADMIN", "PARKING_LEADER", "MAINTENANCE_TEAM")
                        .requestMatchers(HttpMethod.POST, "/api/parking").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/parking/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/parking/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/incidents", "/api/incidents/*")
                        .hasAnyRole("ADMIN", "PARKING_LEADER", "MAINTENANCE_TEAM")
                        .requestMatchers(HttpMethod.POST, "/api/incidents")
                        .hasAnyRole("ADMIN", "PARKING_LEADER", "MAINTENANCE_TEAM")
                        .requestMatchers(HttpMethod.PUT, "/api/incidents/*")
                        .hasAnyRole("ADMIN", "PARKING_LEADER", "MAINTENANCE_TEAM")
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
        // Fail closed: ni anónimo ni bypass de JWT cuando falta la configuración.
        if (issuerUri == null || issuerUri.isBlank()
                || clientId == null || clientId.isBlank()) {
            return token -> {
                throw new BadJwtException(
                        "Configure COGNITO_ISSUER_URI y COGNITO_APP_CLIENT_ID para acceder a la API del BFF");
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

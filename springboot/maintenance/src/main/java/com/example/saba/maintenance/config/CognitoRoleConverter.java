package com.example.saba.maintenance.config;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Convierte exclusivamente grupos funcionales reconocidos de un access token
 * validado.
 */
public final class CognitoRoleConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    private static final Set<String> ROLES = Set.of(
            
            "CUSTOMER", 
            "PARKING_LEADER", 
            "MAINTENANCE_TEAM", 
            "ADMIN");

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        Object claim = jwt.getClaims().get("cognito:groups");
        if (!(claim instanceof Collection<?> groups)) {
            return List.of();
        }
        Set<String> recognized = groups.stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .filter(ROLES::contains)
                .collect(Collectors.toSet());
        if (recognized.size() != 1) {
            return List.of();
        }
        return List.of(new SimpleGrantedAuthority("ROLE_" + recognized.iterator().next()));
    }
}

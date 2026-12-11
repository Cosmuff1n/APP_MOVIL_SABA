package com.example.saba.incidents.config;

import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import static org.junit.jupiter.api.Assertions.*;

class CognitoRoleConverterTest {
    private final CognitoRoleConverter converter = new CognitoRoleConverter();

    private Collection<GrantedAuthority> authorities(Object groups) {
        var builder = Jwt.withTokenValue("test-token").header("alg", "RS256")
                .claim("sub", "test-user").claim("token_use", "access")
                .claim("name", "ADMIN").claim("roles", List.of("ADMIN"));
        if (groups != null) {
            builder.claim("cognito:groups", groups);
        }
        return converter.convert(builder.build());
    }

    @Test void recognizesCustomer() {
        assertEquals(List.of("ROLE_CUSTOMER"), authorities(List.of("CUSTOMER")).stream()
                .map(GrantedAuthority::getAuthority).toList());
    }
    @Test void recognizesAdmin() {
        assertEquals(List.of("ROLE_ADMIN"), authorities(List.of("ADMIN")).stream()
                .map(GrantedAuthority::getAuthority).toList());
    }
    @Test void recognizesParkingLeader() {
        assertEquals(List.of("ROLE_PARKING_LEADER"), authorities(List.of("PARKING_LEADER")).stream()
                .map(GrantedAuthority::getAuthority).toList());
    }
    @Test void recognizesMaintenanceTeam() {
        assertEquals(List.of("ROLE_MAINTENANCE_TEAM"), authorities(List.of("MAINTENANCE_TEAM")).stream()
                .map(GrantedAuthority::getAuthority).toList());
    }
    @Test void rejectsMissingGroupsEvenIfNameIsAdmin() {
        assertTrue(authorities(null).isEmpty());
    }
    @Test void rejectsUnknownGroups() {
        assertTrue(authorities(List.of("UNKNOWN")).isEmpty());
    }
    @Test void rejectsAmbiguousGroups() {
        assertTrue(authorities(List.of("CUSTOMER", "ADMIN")).isEmpty());
    }
    @Test void rejectsMalformedGroups() {
        assertTrue(authorities("ADMIN").isEmpty());
    }
    @Test void ignoresUnrecognizedGroupsAlongsideOneRecognizedRole() {
        assertEquals(List.of("ROLE_CUSTOMER"), authorities(List.of("CUSTOMER", "OTHER")).stream()
                .map(GrantedAuthority::getAuthority).toList());
    }
    @Test void rejectsEmptyGroups() {
        assertTrue(authorities(List.of()).isEmpty());
    }
}

package com.example.saba.bff.config;

import com.example.saba.bff.client.IncidentClient;
import com.example.saba.bff.client.ParkingClient;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class RbacHttpTest {
    @Autowired MockMvc mvc;
    @MockitoBean JwtDecoder decoder;
    @MockitoBean ParkingClient parkingClient;
    @MockitoBean IncidentClient incidentClient;

    @BeforeEach void setup() {
        for (String role : List.of("CUSTOMER", "ADMIN", "PARKING_LEADER", "MAINTENANCE_TEAM")) {
            when(decoder.decode(role)).thenReturn(Jwt.withTokenValue(role)
                    .header("alg", "RS256").claim("sub", "test-user")
                    .claim("cognito:groups", List.of(role)).build());
        }
        when(decoder.decode("UNASSIGNED")).thenReturn(Jwt.withTokenValue("UNASSIGNED")
                .header("alg", "RS256").claim("sub", "test-user").claim("name", "ADMIN").build());
        when(decoder.decode("AMBIGUOUS")).thenReturn(Jwt.withTokenValue("AMBIGUOUS")
                .header("alg", "RS256").claim("sub", "test-user")
                .claim("cognito:groups", List.of("CUSTOMER", "ADMIN")).build());
        when(decoder.decode("INVALID")).thenThrow(new BadJwtException("invalid token"));
    }

    @Test void missingTokenReturns401() throws Exception {
        mvc.perform(get("/api/parking")).andExpect(status().isUnauthorized());
        verifyNoInteractions(parkingClient);
    }
    @Test void invalidTokenReturns401() throws Exception {
        mvc.perform(get("/api/parking").header(HttpHeaders.AUTHORIZATION, "Bearer INVALID"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(parkingClient);
    }
    @Test void customerCanReadParking() throws Exception {
        when(parkingClient.list("Bearer CUSTOMER")).thenReturn(ResponseEntity.ok("[]"));
        mvc.perform(get("/api/parking").header(HttpHeaders.AUTHORIZATION, "Bearer CUSTOMER"))
                .andExpect(status().isOk());
        verify(parkingClient).list("Bearer CUSTOMER");
    }
    @Test void customerCannotCreateParking() throws Exception {
        mvc.perform(post("/api/parking").header(HttpHeaders.AUTHORIZATION, "Bearer CUSTOMER")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(parkingClient);
    }
    @Test void adminCanCreateParking() throws Exception {
        when(parkingClient.create("{}", "Bearer ADMIN")).thenReturn(ResponseEntity.status(201).body("{}"));
        mvc.perform(post("/api/parking").header(HttpHeaders.AUTHORIZATION, "Bearer ADMIN")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isCreated());
        verify(parkingClient).create("{}", "Bearer ADMIN");
    }
    @Test void parkingLeaderCannotPatchParking() throws Exception {
        mvc.perform(patch("/api/parking/1").header(HttpHeaders.AUTHORIZATION, "Bearer PARKING_LEADER")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(parkingClient);
    }
    @Test void maintenanceCannotDeleteParking() throws Exception {
        mvc.perform(delete("/api/parking/1").header(HttpHeaders.AUTHORIZATION, "Bearer MAINTENANCE_TEAM")
                .header(HttpHeaders.IF_MATCH, "1")).andExpect(status().isForbidden());
        verifyNoInteractions(parkingClient);
    }
    @Test void customerCannotReadIncidents() throws Exception {
        mvc.perform(get("/api/incidents").header(HttpHeaders.AUTHORIZATION, "Bearer CUSTOMER"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(incidentClient);
    }
    @Test void maintenanceCanReadIncidents() throws Exception {
        when(incidentClient.list(null, null, "Bearer MAINTENANCE_TEAM")).thenReturn(ResponseEntity.ok("[]"));
        mvc.perform(get("/api/incidents").header(HttpHeaders.AUTHORIZATION, "Bearer MAINTENANCE_TEAM"))
                .andExpect(status().isOk());
        verify(incidentClient).list(null, null, "Bearer MAINTENANCE_TEAM");
    }
    @Test void unassignedAccountCannotReadParking() throws Exception {
        mvc.perform(get("/api/parking").header(HttpHeaders.AUTHORIZATION, "Bearer UNASSIGNED"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(parkingClient);
    }
    @Test void ambiguousAccountCannotCreateParking() throws Exception {
        mvc.perform(post("/api/parking").header(HttpHeaders.AUTHORIZATION, "Bearer AMBIGUOUS")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(parkingClient);
    }
}

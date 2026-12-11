package com.example.saba.parking.config;

import com.example.saba.parking.service.EquipmentService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class EquipmentRbacHttpTest {
    @Autowired MockMvc mvc;
    @MockitoBean JwtDecoder decoder;
    @MockitoBean EquipmentService service;
    @BeforeEach void setup() {
        for (String role : List.of("ADMIN", "CUSTOMER", "PARKING_LEADER", "MAINTENANCE_TEAM")) {
            when(decoder.decode(role)).thenReturn(Jwt.withTokenValue(role).header("alg", "RS256")
                    .claim("sub", "test-user").claim("cognito:groups", List.of(role)).build());
        }
    }
    @Test void customerCannotAccessCatalogDirectly() throws Exception {
        mvc.perform(get("/api/parking/5/services").header(HttpHeaders.AUTHORIZATION, "Bearer CUSTOMER"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }
    @Test void leaderCanReadDirectly() throws Exception {
        when(service.list(5L)).thenReturn(List.of());
        mvc.perform(get("/api/parking/5/services").header(HttpHeaders.AUTHORIZATION, "Bearer PARKING_LEADER"))
                .andExpect(status().isOk());
        verify(service).list(5L);
    }
    @Test void maintenanceCannotDeleteDirectly() throws Exception {
        mvc.perform(delete("/api/parking/5/services/2").header(HttpHeaders.AUTHORIZATION, "Bearer MAINTENANCE_TEAM")
                .header(HttpHeaders.IF_MATCH, "0")).andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }
    @Test void adminCanRetireDirectly() throws Exception {
        mvc.perform(delete("/api/parking/5/services/2").header(HttpHeaders.AUTHORIZATION, "Bearer ADMIN")
                .header(HttpHeaders.IF_MATCH, "0")).andExpect(status().isNoContent());
        verify(service).retire(5L, 2L, 0L);
    }
}

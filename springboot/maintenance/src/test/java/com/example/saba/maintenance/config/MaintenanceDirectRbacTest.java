package com.example.saba.maintenance.config;

import com.example.saba.maintenance.service.ScheduledMaintenanceService;
import com.example.saba.maintenance.dto.MaintenanceDto;
import com.example.saba.maintenance.dto.MaintenanceRequest;
import org.springframework.test.context.ActiveProfiles;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class MaintenanceDirectRbacTest {
    @Autowired MockMvc mvc;
    @MockitoBean JwtDecoder decoder;
    @MockitoBean ScheduledMaintenanceService dependency;
    private static final String PATH = "/api/parking/5/maintenances";
    private static final String BODY = """
            {"serviceId":8,"title":"Trabajo","notes":"","scheduledDate":"2026-12-31","intervalDays":7,"clientKey":"39ed4115-f349-4f49-a3f1-9b73e75a91c9"}
            """;
    @BeforeEach void setup() {
        for (String role : List.of("ADMIN", "CUSTOMER", "PARKING_LEADER", "MAINTENANCE_TEAM")) {
            when(decoder.decode(role)).thenReturn(Jwt.withTokenValue(role).header("alg", "RS256")
                    .claim("sub", "test-user").claim("cognito:groups", List.of(role)).build());
        }
        when(decoder.decode("NONE")).thenReturn(Jwt.withTokenValue("NONE").header("alg", "RS256")
                .claim("sub", "test-user").claim("name", "ADMIN").build());
    }
    @Test void anonymousAndCustomerAreDenied() throws Exception {
        mvc.perform(get(PATH)).andExpect(status().isUnauthorized());
        mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer CUSTOMER")).andExpect(status().isForbidden());
        mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer NONE")).andExpect(status().isForbidden());
        verifyNoInteractions(dependency);
    }
    @Test void technicianCanList() throws Exception {
        when(dependency.list(5L)).thenReturn(List.of());
        mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer MAINTENANCE_TEAM")).andExpect(status().isOk());
        verify(dependency).list(5L);
    }
    @Test void technicianCannotCreateEditCancelOrArchive() throws Exception {
        mvc.perform(post(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer MAINTENANCE_TEAM").contentType(MediaType.APPLICATION_JSON).content(BODY)).andExpect(status().isForbidden());
        mvc.perform(put(PATH + "/2").header(HttpHeaders.AUTHORIZATION, "Bearer MAINTENANCE_TEAM").contentType(MediaType.APPLICATION_JSON).content(BODY)).andExpect(status().isForbidden());
        mvc.perform(post(PATH + "/2/cancel").header(HttpHeaders.AUTHORIZATION, "Bearer MAINTENANCE_TEAM").header(HttpHeaders.IF_MATCH, "0")).andExpect(status().isForbidden());
        mvc.perform(delete(PATH + "/2").header(HttpHeaders.AUTHORIZATION, "Bearer MAINTENANCE_TEAM").header(HttpHeaders.IF_MATCH, "0")).andExpect(status().isForbidden());
        verifyNoInteractions(dependency);
    }
    @Test void technicianCanStart() throws Exception {
        when(dependency.start(5L, 2L, 0L)).thenReturn(new MaintenanceDto(2, 5, 8, "Barrera", "Trabajo", "", "2026-12-31", 7, "IN_PROGRESS", 1, 100, null, false));
        mvc.perform(post(PATH + "/2/start").header(HttpHeaders.AUTHORIZATION, "Bearer MAINTENANCE_TEAM").header(HttpHeaders.IF_MATCH, "0")).andExpect(status().isOk());
        verify(dependency).start(5L, 2L, 0L);
    }
    @Test void leaderCanCreateButNotArchive() throws Exception {
        when(dependency.create(eq(5L), any(MaintenanceRequest.class))).thenReturn(new MaintenanceDto(2, 5, 8, "Barrera", "Trabajo", "", "2026-12-31", 7, "PENDING", 0, 100, null, false));
        mvc.perform(post(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer PARKING_LEADER").contentType(MediaType.APPLICATION_JSON).content(BODY)).andExpect(status().isCreated());
        verify(dependency).create(eq(5L), any(MaintenanceRequest.class));
        mvc.perform(delete(PATH + "/2").header(HttpHeaders.AUTHORIZATION, "Bearer PARKING_LEADER").header(HttpHeaders.IF_MATCH, "0")).andExpect(status().isForbidden());
    }
    @Test void adminCanArchive() throws Exception {

        mvc.perform(delete(PATH + "/2").header(HttpHeaders.AUTHORIZATION, "Bearer ADMIN").header(HttpHeaders.IF_MATCH, "0")).andExpect(status().isNoContent());
        verify(dependency).archive(5L, 2L, 0L);
    }
}

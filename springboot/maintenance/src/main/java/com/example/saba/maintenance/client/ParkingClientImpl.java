package com.example.saba.maintenance.client;

import java.time.Duration;
import java.util.Optional;
import java.util.Map;
import java.util.List;
import java.util.HashMap;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ParkingClientImpl implements ParkingClient {

    private final RestClient client;

    public ParkingClientImpl(@Value("${saba.services.parking.base-url}") String baseUrl) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    // Full DTO matches Parking's published contract; only identity/name are needed here.
    public record EquipmentResponse(Long id, Long parkingId, String name, String type,
            String detail, String status, String problem, Long revision, Long updatedAt) {

    }

    private String bearer() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwt) || !jwt.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Falta sesion Cognito");
        }
        return "Bearer " + jwt.getToken().getTokenValue();
    }

    private EquipmentSnapshot checked(EquipmentResponse response, long parkingId) {
        if (response == null || response.id() == null || response.id() <= 0 || response.parkingId() == null
                || response.parkingId() != parkingId || response.name() == null || response.name().isBlank()
                || response.name().length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Respuesta de Parking no valida");
        }
        return new EquipmentSnapshot(response.id(), response.parkingId(), response.name());
    }

    @Override
    public Map<Long, EquipmentSnapshot> listActiveEquipment(long parkingId) {
        try {
            var responses = client.get().uri("/api/parking/{parkingId}/services", parkingId)
                    .header(HttpHeaders.AUTHORIZATION, bearer()).retrieve()
                    .body(new ParameterizedTypeReference<List<EquipmentResponse>>() {
                    });
            if (responses == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Catalogo remoto vacio o invalido");
            }
            var result = new HashMap<Long, EquipmentSnapshot>();
            for (var response : responses) {
                var snapshot = checked(response, parkingId);
                if (result.putIfAbsent(snapshot.id(), snapshot) != null) {
                    throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Catalogo remoto con IDs duplicados");
                }
            }
            return Map.copyOf(result);
        } catch (HttpClientErrorException.NotFound exception) {
            return Map.of(); // Parking no existe: conservar historial de Maintenance.
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No se pudo consultar Parking");
        }
    }

    @Override
    public Optional<EquipmentSnapshot> findActiveEquipment(long parkingId, long serviceId) {
        try {
            var response = client.get().uri("/api/parking/{parkingId}/services/{serviceId}", parkingId, serviceId)
                    .header(HttpHeaders.AUTHORIZATION, bearer()).retrieve().body(EquipmentResponse.class);
            var snapshot = checked(response, parkingId);
            if (snapshot.id() != serviceId) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Identidad remota no valida");
            }
            return Optional.of(snapshot);
        } catch (HttpClientErrorException.NotFound exception) {
            return Optional.empty();
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No se pudo consultar Parking");
        }
    }
}

package com.example.saba.bff.client;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Component
public class MaintenanceClientImpl implements MaintenanceClient {

    private static final String COLLECTION = "/api/parking/{parkingId}/maintenances";
    private static final String ITEM = COLLECTION + "/{id}";
    private final RestClient client;

    public MaintenanceClientImpl(@Value("${saba.services.maintenance.base-url:${MAINTENANCE_BASE_URL:http://maintenance:8083}}") String baseUrl) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(15));
        client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    // Keep upstream status (including 400/404/409) and JSON; do not forward hop-by-hop headers.
    private ResponseEntity<String> forward(RestClient.RequestHeadersSpec<?> request) {
        try {
            var upstream = request.retrieve().onStatus(status -> status.isError(), (sent, response) -> {
            }).toEntity(String.class);
            var result = ResponseEntity.status(upstream.getStatusCode());
            if (upstream.getHeaders().getContentType() != null) {
                result.contentType(upstream.getHeaders().getContentType());
            }
            if (upstream.getHeaders().getLocation() != null) {
                result.location(upstream.getHeaders().getLocation());
            }
            return result.body(upstream.getBody());
        } catch (ResourceAccessException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Maintenance no responde");
        }
    }

    @Override
    public ResponseEntity<String> list(long parkingId, String authorization) {
        return forward(client.get().uri(COLLECTION, parkingId).header(HttpHeaders.AUTHORIZATION, authorization));
    }

    @Override
    public ResponseEntity<String> get(long parkingId, long id, String authorization) {
        return forward(client.get().uri(ITEM, parkingId, id).header(HttpHeaders.AUTHORIZATION, authorization));
    }

    @Override
    public ResponseEntity<String> create(long parkingId, String body, String authorization) {
        return forward(client.post().uri(COLLECTION, parkingId).header(HttpHeaders.AUTHORIZATION, authorization)
                .contentType(MediaType.APPLICATION_JSON).body(body));
    }

    @Override
    public ResponseEntity<String> update(long parkingId, long id, String body, String authorization) {
        return forward(client.put().uri(ITEM, parkingId, id).header(HttpHeaders.AUTHORIZATION, authorization)
                .contentType(MediaType.APPLICATION_JSON).body(body));
    }

    @Override
    public ResponseEntity<String> transition(long parkingId, long id, String action, String revision, String authorization) {
        if (!Set.of("start", "complete", "cancel").contains(action)) {
            throw new IllegalArgumentException("action");
        }
        return forward(client.post().uri(ITEM + "/{action}", parkingId, id, action)
                .header(HttpHeaders.AUTHORIZATION, authorization).header(HttpHeaders.IF_MATCH, revision));
    }

    @Override
    public ResponseEntity<String> archive(long parkingId, long id, String revision, String authorization) {
        return forward(client.delete().uri(ITEM, parkingId, id)
                .header(HttpHeaders.AUTHORIZATION, authorization).header(HttpHeaders.IF_MATCH, revision));
    }
}

package com.example.saba.bff.client;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class EquipmentClientImpl implements EquipmentClient {

    private final RestClient client;
    private static final String COLLECTION = "/api/parking/{parkingId}/services";
    private static final String ITEM = COLLECTION + "/{serviceId}";

    @Autowired
    public EquipmentClientImpl(@Value("${saba.services.parking.base-url}") String baseUrl) {
        var httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        var factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    EquipmentClientImpl(RestClient client) {
        this.client = client;
    }

    /**
     * Conserva estado, cuerpo y metadatos necesarios, sin reenviar encabezados
     * de transporte. Tomcat calcula Transfer-Encoding y Content-Length.
     */
    private ResponseEntity<String> sanitizeResponse(ResponseEntity<String> response) {
        HttpHeaders headers = new HttpHeaders();
        if (response.getHeaders().getContentType() != null) {
            headers.setContentType(response.getHeaders().getContentType());
        }
        if (response.getHeaders().getLocation() != null) {
            headers.setLocation(response.getHeaders().getLocation());
        }
        return new ResponseEntity<>(response.getBody(), headers, response.getStatusCode());
    }

    @Override
    public ResponseEntity<String> list(long parkingId, String authorization) {
        return sanitizeResponse(client.get().uri(COLLECTION, parkingId)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .retrieve().toEntity(String.class));
    }

    @Override
    public ResponseEntity<String> get(long parkingId, long serviceId, String authorization) {
        return sanitizeResponse(client.get().uri(ITEM, parkingId, serviceId)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .retrieve().toEntity(String.class));
    }

    @Override
    public ResponseEntity<String> create(long parkingId, String json, String authorization) {
        return sanitizeResponse(client.post().uri(COLLECTION, parkingId)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .contentType(MediaType.APPLICATION_JSON).body(json)
                .retrieve().toEntity(String.class));
    }

    @Override
    public ResponseEntity<String> update(long parkingId, long serviceId, String json, String authorization) {
        return sanitizeResponse(client.put().uri(ITEM, parkingId, serviceId)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .contentType(MediaType.APPLICATION_JSON).body(json)
                .retrieve().toEntity(String.class));
    }

    @Override
    public ResponseEntity<String> retire(long parkingId, long serviceId, String revision, String authorization) {
        return sanitizeResponse(client.delete().uri(ITEM, parkingId, serviceId)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .header(HttpHeaders.IF_MATCH, revision)
                .retrieve().toEntity(String.class));
    }
}

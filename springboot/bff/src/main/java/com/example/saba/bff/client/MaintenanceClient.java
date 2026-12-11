package com.example.saba.bff.client;

import org.springframework.http.ResponseEntity;

public interface MaintenanceClient {

    ResponseEntity<String> list(long parkingId, String authorization);

    ResponseEntity<String> get(long parkingId, long id, String authorization);

    ResponseEntity<String> create(long parkingId, String body, String authorization);

    ResponseEntity<String> update(long parkingId, long id, String body, String authorization);

    ResponseEntity<String> transition(long parkingId, long id, String action, String revision, String authorization);

    ResponseEntity<String> archive(long parkingId, long id, String revision, String authorization);
}

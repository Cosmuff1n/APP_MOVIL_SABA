package com.example.saba.bff.client;

import org.springframework.http.ResponseEntity;

public interface EquipmentClient {

    ResponseEntity<String> list(long parkingId, String authorization);

    ResponseEntity<String> get(long parkingId, long serviceId, String authorization);

    ResponseEntity<String> create(long parkingId, String json, String authorization);

    ResponseEntity<String> update(long parkingId, long serviceId, String json, String authorization);

    ResponseEntity<String> retire(long parkingId, long serviceId, String revision, String authorization);
}

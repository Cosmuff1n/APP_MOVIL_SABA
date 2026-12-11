package com.example.saba.bff.controller;

import com.example.saba.bff.client.EquipmentClient;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/parking/{parkingId}/services")
public class EquipmentBffController {

    private final EquipmentClient client;

    public EquipmentBffController(EquipmentClient client) {
        this.client = client;
    }

    @GetMapping
    public ResponseEntity<String> list(@PathVariable long parkingId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return client.list(parkingId, authorization);
    }

    @GetMapping("/{serviceId}")
    public ResponseEntity<String> get(@PathVariable long parkingId,
            @PathVariable long serviceId, @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return client.get(parkingId, serviceId, authorization);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> create(@PathVariable long parkingId, @RequestBody String json,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return client.create(parkingId, json, authorization);
    }

    @PutMapping(value = "/{serviceId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> update(@PathVariable long parkingId, @PathVariable long serviceId,
            @RequestBody String json, @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return client.update(parkingId, serviceId, json, authorization);
    }

    @DeleteMapping("/{serviceId}")
    public ResponseEntity<String> retire(@PathVariable long parkingId,
            @PathVariable long serviceId, @RequestHeader(HttpHeaders.IF_MATCH) String revision,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return client.retire(parkingId, serviceId, revision, authorization);
    }
}

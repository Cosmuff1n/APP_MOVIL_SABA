package com.example.saba.bff.controller;

import com.example.saba.bff.client.MaintenanceClient;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/parking/{parkingId}/maintenances")
public class MaintenanceBffController {

    private final MaintenanceClient client;

    public MaintenanceBffController(MaintenanceClient client) {
        this.client = client;
    }

    @GetMapping
    public ResponseEntity<String> list(@PathVariable long parkingId, @RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        return client.list(parkingId, auth);
    }

    @GetMapping("/{id}")
    public ResponseEntity<String> get(@PathVariable long parkingId, @PathVariable long id,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        return client.get(parkingId, id, auth);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> create(@PathVariable long parkingId, @RequestBody String body,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        return client.create(parkingId, body, auth);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> update(@PathVariable long parkingId, @PathVariable long id, @RequestBody String body,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        return client.update(parkingId, id, body, auth);
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<String> start(@PathVariable long parkingId, @PathVariable long id,
            @RequestHeader(HttpHeaders.IF_MATCH) String revision, @RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        return client.transition(parkingId, id, "start", revision, auth);
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<String> complete(@PathVariable long parkingId, @PathVariable long id,
            @RequestHeader(HttpHeaders.IF_MATCH) String revision, @RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        return client.transition(parkingId, id, "complete", revision, auth);
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<String> cancel(@PathVariable long parkingId, @PathVariable long id,
            @RequestHeader(HttpHeaders.IF_MATCH) String revision, @RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        return client.transition(parkingId, id, "cancel", revision, auth);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> archive(@PathVariable long parkingId, @PathVariable long id,
            @RequestHeader(HttpHeaders.IF_MATCH) String revision, @RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        return client.archive(parkingId, id, revision, auth);
    }
}

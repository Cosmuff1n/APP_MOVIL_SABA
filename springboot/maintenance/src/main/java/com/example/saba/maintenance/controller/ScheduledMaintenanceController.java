package com.example.saba.maintenance.controller;

import com.example.saba.maintenance.dto.MaintenanceDto;
import com.example.saba.maintenance.dto.MaintenanceRequest;
import com.example.saba.maintenance.service.ScheduledMaintenanceService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/parking/{parkingId}/maintenances")
public class ScheduledMaintenanceController {

    private final ScheduledMaintenanceService service;

    public ScheduledMaintenanceController(ScheduledMaintenanceService service) {
        this.service = service;
    }

    @GetMapping
    public List<MaintenanceDto> list(@PathVariable long parkingId) {
        return service.list(parkingId);
    }

    @GetMapping("/{id}")
    public MaintenanceDto get(@PathVariable long parkingId, @PathVariable long id) {
        return service.get(parkingId, id);
    }

    @PostMapping
    public ResponseEntity<MaintenanceDto> create(@PathVariable long parkingId, @Valid @RequestBody MaintenanceRequest request) {
        var result = service.create(parkingId, request);
        return ResponseEntity.created(URI.create("/api/parking/" + parkingId + "/maintenances/" + result.id())).body(result);
    }

    @PutMapping("/{id}")
    public MaintenanceDto update(@PathVariable long parkingId, @PathVariable long id,
            @Valid @RequestBody MaintenanceRequest request) {
        return service.update(parkingId, id, request);
    }

    @PostMapping("/{id}/start")
    public MaintenanceDto start(@PathVariable long parkingId, @PathVariable long id,
            @RequestHeader("If-Match") long revision) {
        return service.start(parkingId, id, revision);
    }

    @PostMapping("/{id}/complete")
    public MaintenanceDto complete(@PathVariable long parkingId, @PathVariable long id,
            @RequestHeader("If-Match") long revision) {
        return service.complete(parkingId, id, revision);
    }

    @PostMapping("/{id}/cancel")
    public MaintenanceDto cancel(@PathVariable long parkingId, @PathVariable long id,
            @RequestHeader("If-Match") long revision) {
        return service.cancel(parkingId, id, revision);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> archive(@PathVariable long parkingId, @PathVariable long id,
            @RequestHeader("If-Match") long revision) {
        service.archive(parkingId, id, revision);
        return ResponseEntity.noContent().build();
    }
}

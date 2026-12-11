package com.example.saba.parking.controller;

import com.example.saba.parking.dto.EquipmentDto;
import com.example.saba.parking.dto.EquipmentRequest;
import com.example.saba.parking.exception.InvalidParkingException;
import com.example.saba.parking.service.EquipmentService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/parking/{parkingId}/services")
public class EquipmentController {

    private final EquipmentService service;

    public EquipmentController(EquipmentService service) {
        this.service = service;
    }

    @GetMapping
    public List<EquipmentDto> list(@PathVariable long parkingId) {
        return service.list(parkingId);
    }

    @GetMapping("/{serviceId}")
    public EquipmentDto get(@PathVariable long parkingId, @PathVariable long serviceId) {
        return service.get(parkingId, serviceId);
    }

    @PostMapping
    public ResponseEntity<EquipmentDto> create(@PathVariable long parkingId,
            @Valid @RequestBody EquipmentRequest request) {
        var result = service.create(parkingId, request);
        return ResponseEntity.created(URI.create("/api/parking/" + parkingId + "/services/" + result.id())).body(result);
    }

    @PutMapping("/{serviceId}")
    public EquipmentDto update(@PathVariable long parkingId, @PathVariable long serviceId,
            @Valid @RequestBody EquipmentRequest request) {
        return service.update(parkingId, serviceId, request);
    }

    @DeleteMapping("/{serviceId}")
    public ResponseEntity<Void> retire(@PathVariable long parkingId, @PathVariable long serviceId,
            @RequestHeader("If-Match") String revision) {
        long parsed;
        try {
            parsed = Long.parseLong(revision.trim());
        } catch (NumberFormatException exception) {
            throw new InvalidParkingException("If-Match debe ser una revision numerica");
        }
        service.retire(parkingId, serviceId, parsed);
        return ResponseEntity.noContent().build();
    }
}

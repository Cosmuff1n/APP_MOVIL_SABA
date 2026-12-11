package com.example.saba.parking.serviceimpl;

import com.example.saba.parking.dto.EquipmentRequest;
import com.example.saba.parking.exception.InvalidParkingException;
import com.example.saba.parking.exception.ParkingNotFoundException;
import com.example.saba.parking.model.ParkingEntity;
import com.example.saba.parking.repository.EquipmentRepository;
import com.example.saba.parking.repository.ParkingRepository;
import com.example.saba.parking.service.EquipmentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class EquipmentServiceIntegrationTest {
    @Autowired EquipmentService service;
    @Autowired ParkingRepository parkings;
    @Autowired EquipmentRepository equipment;

    private long parking() {
        return parkings.saveAndFlush(new ParkingEntity("Centro", "", "", 10, 5, true, 1000L)).getId();
    }
    private EquipmentRequest request(String name, String status, Long revision) {
        return new EquipmentRequest(name, "Barrera", "Entrada", status, "Motor", revision);
    }
    @Test void createsAndListsServerIdentity() {
        long parkingId = parking();
        var saved = service.create(parkingId, request(" Barrera A ", "operativo", null));
        assertTrue(saved.id() > 0);
        assertEquals(parkingId, saved.parkingId());
        assertEquals("Barrera A", saved.name());
        assertNull(saved.problem());
        assertEquals(saved, service.get(parkingId, saved.id()));
        assertEquals(1, service.list(parkingId).size());
    }
    @Test void updatesFieldsAndIncrementsRevision() {
        long parkingId = parking();
        var saved = service.create(parkingId, request("Barrera A", "operativo", null));
        var updated = service.update(parkingId, saved.id(), request("Barrera B", "degradado", saved.revision()));
        assertEquals(saved.id(), updated.id());
        assertEquals("degradado", updated.status());
        assertEquals("Motor", updated.problem());
        assertTrue(updated.revision() > saved.revision());
    }
    @Test void rejectsStaleRevision() {
        long parkingId = parking();
        var saved = service.create(parkingId, request("A", "operativo", null));
        service.update(parkingId, saved.id(), request("B", "degradado", saved.revision()));
        var error = assertThrows(ResponseStatusException.class,
                () -> service.update(parkingId, saved.id(), request("C", "operativo", saved.revision())));
        assertEquals(409, error.getStatusCode().value());
    }
    @Test void rejectsEquipmentFromAnotherParking() {
        long parkingId = parking();
        long otherParking = parking();
        var saved = service.create(parkingId, request("Barrera", "operativo", null));
        var error = assertThrows(ResponseStatusException.class, () -> service.get(otherParking, saved.id()));
        assertEquals(404, error.getStatusCode().value());
    }
    @Test void retirementPreservesRecordButHidesItFromCatalog() {
        long parkingId = parking();
        var saved = service.create(parkingId, request("Equipo", "operativo", null));
        service.retire(parkingId, saved.id(), saved.revision());
        assertTrue(service.list(parkingId).isEmpty());
        assertTrue(equipment.findById(saved.id()).orElseThrow().isRetired());
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> service.get(parkingId, saved.id())).getStatusCode().value());
    }
    @Test void rejectsMissingParking() {
        assertThrows(ParkingNotFoundException.class, () -> service.create(Long.MAX_VALUE, request("A", "operativo", null)));
    }
    @Test void rejectsUnknownStatus() {
        assertThrows(InvalidParkingException.class, () -> service.create(parking(), request("A", "inventado", null)));
    }
}

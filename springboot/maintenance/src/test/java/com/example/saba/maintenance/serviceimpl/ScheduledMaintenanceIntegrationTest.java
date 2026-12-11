package com.example.saba.maintenance.serviceimpl;

import com.example.saba.maintenance.dto.*;
import com.example.saba.maintenance.model.ScheduledMaintenanceEntity;
import com.example.saba.maintenance.repository.ScheduledMaintenanceRepository;
import com.example.saba.maintenance.client.ParkingClient;
import com.example.saba.maintenance.client.ParkingClient.EquipmentSnapshot;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import java.util.Optional;
import java.util.Map;
import static org.mockito.Mockito.*;
import com.example.saba.maintenance.service.ScheduledMaintenanceService;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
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
class ScheduledMaintenanceIntegrationTest {
    @Autowired ScheduledMaintenanceService service;
    @MockitoBean ParkingClient parkingClient;
    private long nextParkingId = 10;
    @Autowired ScheduledMaintenanceRepository schedules;
    private long parking() { return nextParkingId++; }
    private EquipmentSnapshot equipment(long parkingId) {
        var selected = new EquipmentSnapshot(parkingId * 10, parkingId, "Barrera");
        when(parkingClient.findActiveEquipment(parkingId, selected.id())).thenReturn(Optional.of(selected));
        when(parkingClient.listActiveEquipment(parkingId)).thenReturn(Map.of(selected.id(), selected));
        return selected;
    }
    private MaintenanceRequest request(long equipmentId, int interval) {
        return new MaintenanceRequest(equipmentId, " Lubricar ", "Notas", LocalDate.now(ZoneId.of("America/Santiago")).plusDays(1).toString(),
                interval, UUID.randomUUID().toString(), null);
    }
    @Test void createsListsAndReplaysSameRequestWithoutDuplicate() {
        long parkingId = parking();
        var body = request(equipment(parkingId).id(), 0);
        var item = service.create(parkingId, body);
        assertEquals("Lubricar", item.title());
        assertEquals("PENDING", item.status());
        assertEquals(item, service.get(parkingId, item.id()));
        assertEquals(item.id(), service.create(parkingId, body).id());
        assertEquals(1, service.list(parkingId).size());
    }
    @Test void rejectsEquipmentFromDifferentParkingAndMissingDate() {
        long parkingId = parking();
        long otherEquipment = equipment(parking()).id();
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> service.create(parkingId, request(otherEquipment, 0))).getStatusCode().value());
        assertEquals(400, assertThrows(ResponseStatusException.class, () -> service.create(parkingId,
                new MaintenanceRequest(otherEquipment, "Trabajo", "", "2026-02-29", 0, UUID.randomUUID().toString(), null))).getStatusCode().value());
    }
    @Test void updateRejectsOldRevisionAndCompletedRecords() {
        long parkingId = parking(); long equipmentId = equipment(parkingId).id();
        var item = service.create(parkingId, request(equipmentId, 0));
        var changed = new MaintenanceRequest(equipmentId, "Revisión", "", "2027-01-01", 0, null, item.revision());
        var updated = service.update(parkingId, item.id(), changed);
        assertTrue(updated.revision() > item.revision());
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.update(parkingId, item.id(), changed)).getStatusCode().value());
        var started = service.start(parkingId, item.id(), updated.revision());
        var completed = service.complete(parkingId, item.id(), started.revision());
        assertEquals("COMPLETED", completed.status());
        assertEquals(1, service.list(parkingId).size());
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.archive(parkingId, item.id(), completed.revision())).getStatusCode().value());
    }
    @Test void recurringCompletionCreatesExactlyOneNextOccurrence() {
        long parkingId = parking();
        var item = service.create(parkingId, request(equipment(parkingId).id(), 7));
        var started = service.start(parkingId, item.id(), item.revision());
        var completed = service.complete(parkingId, item.id(), started.revision());
        assertEquals("COMPLETED", completed.status());
        var next = service.list(parkingId).stream().filter(record -> record.previousId() != null).findFirst().orElseThrow();
        assertEquals(item.id(), next.previousId().longValue());
        assertEquals("PENDING", next.status());
        assertEquals(LocalDate.parse(item.scheduledDate()).plusDays(7).toString(), next.scheduledDate());
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.complete(parkingId, item.id(), started.revision())).getStatusCode().value());
        assertEquals(2, service.list(parkingId).size());
    }
    @Test void cancellationStopsRecurrenceAndArchivePreservesRow() {
        long parkingId = parking();
        var item = service.create(parkingId, request(equipment(parkingId).id(), 7));
        var cancelled = service.cancel(parkingId, item.id(), item.revision());
        assertEquals("CANCELLED", cancelled.status());
        assertEquals(1, service.list(parkingId).size());
        service.archive(parkingId, item.id(), cancelled.revision());
        assertTrue(service.list(parkingId).isEmpty());
        assertTrue(schedules.findById(item.id()).orElseThrow().isArchived());
    }
    @Test void retiredEquipmentBlocksNewStartButPreservesHistory() {
        long parkingId = parking(); var selected = equipment(parkingId);
        var item = service.create(parkingId, request(selected.id(), 7));
        when(parkingClient.findActiveEquipment(parkingId, selected.id())).thenReturn(Optional.empty());
        assertTrue(service.get(parkingId, item.id()).equipmentRetired());
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.start(parkingId, item.id(), item.revision())).getStatusCode().value());
    }
}

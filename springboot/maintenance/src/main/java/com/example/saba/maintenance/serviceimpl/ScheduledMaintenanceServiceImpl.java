package com.example.saba.maintenance.serviceimpl;

import com.example.saba.maintenance.dto.MaintenanceDto;
import com.example.saba.maintenance.dto.MaintenanceRequest;
import com.example.saba.maintenance.client.ParkingClient;
import com.example.saba.maintenance.client.ParkingClient.EquipmentSnapshot;
import com.example.saba.maintenance.model.ScheduledMaintenanceEntity;
import com.example.saba.maintenance.model.ScheduledMaintenanceEntity.Status;
import com.example.saba.maintenance.repository.ScheduledMaintenanceRepository;
import com.example.saba.maintenance.service.ScheduledMaintenanceService;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class ScheduledMaintenanceServiceImpl implements ScheduledMaintenanceService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Santiago");
    private final ScheduledMaintenanceRepository schedules;
    private final ParkingClient parkingClient;

    public ScheduledMaintenanceServiceImpl(ScheduledMaintenanceRepository schedules,
            ParkingClient parkingClient) {
        this.schedules = schedules;
        this.parkingClient = parkingClient;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MaintenanceDto> list(long parkingId) {
        requirePositiveParkingId(parkingId);
        var records = schedules.findByParkingIdAndArchivedFalseOrderByScheduledDateAscIdAsc(parkingId);
        if (records.isEmpty()) {
            return List.of();
        }
        var equipmentById = parkingClient.listActiveEquipment(parkingId);
        return records.stream().map(item -> toDto(item, Optional.ofNullable(equipmentById.get(item.getEquipmentId())))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MaintenanceDto get(long parkingId, long id) {
        return toDto(find(parkingId, id));
    }

    @Override
    public MaintenanceDto create(long parkingId, MaintenanceRequest request) {
        var normalized = validate(request);
        if (request.revision() != null) {
            throw invalid("POST no admite revision");
        }
        String key = validateKey(request.clientKey());
        requirePositiveParkingId(parkingId);
        var existing = schedules.findByClientKey(key);
        if (existing.isPresent()) {
            var item = existing.get();
            if (item.isArchived() || item.getParkingId() != parkingId
                    || !Objects.equals(item.getEquipmentId(), request.serviceId())
                    || !item.getTitle().equals(normalized.title()) || !item.getNotes().equals(normalized.notes())
                    || !item.getScheduledDate().equals(normalized.date()) || item.getIntervalDays() != normalized.intervalDays()) {
                throw conflict("Clave de solicitud ya utilizada; actualice la lista");
            }
            return toDto(item);
        }
        var selected = activeEquipment(parkingId, request.serviceId());
        return toDto(schedules.saveAndFlush(new ScheduledMaintenanceEntity(parkingId, selected.id(), selected.name(), key, null,
                normalized.title(), normalized.notes(), normalized.date(), normalized.intervalDays(), System.currentTimeMillis())), Optional.of(selected));
    }

    @Override
    public MaintenanceDto update(long parkingId, long id, MaintenanceRequest request) {
        var normalized = validate(request);
        if (request.clientKey() != null) {
            throw invalid("PUT no admite clientKey");
        }
        var item = find(parkingId, id);
        revision(item, request.revision());
        if (item.getStatus() != Status.PENDING) {
            throw conflict("Solo se editan mantenimientos pendientes");
        }
        var selected = activeEquipment(parkingId, request.serviceId());
        item.edit(parkingId, selected.id(), selected.name(), normalized.title(), normalized.notes(), normalized.date(), normalized.intervalDays(), System.currentTimeMillis());
        return toDto(schedules.saveAndFlush(item), Optional.of(selected));
    }

    @Override
    public MaintenanceDto start(long parkingId, long id, long revision) {
        var item = find(parkingId, id);
        revision(item, revision);
        var selected = lookup(item);
        if (selected.isEmpty()) {
            throw conflict("Equipo retirado o no disponible en el catalogo; cancele la programacion");
        }
        return move(item, Status.IN_PROGRESS, selected);
    }

    @Override
    public MaintenanceDto complete(long parkingId, long id, long revision) {
        var item = find(parkingId, id);
        revision(item, revision);
        var selected = lookup(item);
        var result = move(item, Status.COMPLETED, selected); // flush version before creating successor
        if (selected.isPresent()) {
            MaintenanceRules.nextDate(item.getScheduledDate(), item.getIntervalDays(), LocalDate.now(BUSINESS_ZONE))
                    .ifPresent(date -> schedules.saveAndFlush(new ScheduledMaintenanceEntity(item.getParkingId(), item.getEquipmentId(), selected.get().name(),
                            UUID.randomUUID().toString(), item.getId(), item.getTitle(), item.getNotes(), date,
                            item.getIntervalDays(), System.currentTimeMillis())));
        }
        return result;
    }

    @Override
    public MaintenanceDto cancel(long parkingId, long id, long revision) {
        var item = find(parkingId, id);
        revision(item, revision);
        return move(item, Status.CANCELLED, lookup(item));
    }

    @Override
    public void archive(long parkingId, long id, long revision) {
        var item = find(parkingId, id);
        revision(item, revision);
        if (item.getStatus() != Status.CANCELLED && item.getStatus() != Status.PENDING) {
            throw conflict("Solo se archivan mantenimientos pendientes o cancelados");
        }
        item.archive(System.currentTimeMillis());
        schedules.saveAndFlush(item);
    }

    private MaintenanceDto move(ScheduledMaintenanceEntity item, Status target, Optional<EquipmentSnapshot> selected) {
        if (!MaintenanceRules.canMove(item.getStatus(), target)) {
            throw conflict("Transicion de estado no valida");
        }
        item.moveTo(target, System.currentTimeMillis());
        return toDto(schedules.saveAndFlush(item), selected);
    }

    private void requirePositiveParkingId(long id) {
        if (id <= 0) {
            throw invalid("parkingId debe ser positivo");
        }
    }

    private EquipmentSnapshot activeEquipment(long parkingId, long serviceId) {
        return parkingClient.findActiveEquipment(parkingId, serviceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipo activo no encontrado en el estacionamiento"));
    }

    private ScheduledMaintenanceEntity find(long parkingId, long id) {
        if (parkingId <= 0 || id <= 0) {
            throw invalid("IDs deben ser positivos");
        }
        return schedules.findByIdAndParkingIdAndArchivedFalse(id, parkingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Mantenimiento no encontrado"));
    }

    private void revision(ScheduledMaintenanceEntity item, Long revision) {
        if (revision == null || revision < 0) {
            throw invalid("revision obligatoria y no negativa");
        }
        if (!Objects.equals(item.getRevision(), revision)) {
            throw conflict("Registro modificado; actualice la lista");
        }
    }

    private record Normalized(String title, String notes, LocalDate date, int intervalDays) {

    }

    private Normalized validate(MaintenanceRequest request) {
        if (request == null || request.serviceId() == null || request.serviceId() <= 0
                || request.title() == null || request.title().isBlank() || request.title().trim().length() > 150
                || request.intervalDays() == null || request.intervalDays() < 0 || request.intervalDays() > 365
                || request.scheduledDate() == null || !request.scheduledDate().matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
            throw invalid("Equipo, titulo, fecha e intervalo validos son obligatorios");
        }
        String notes = request.notes() == null ? "" : request.notes().trim();
        if (notes.length() > 1000) {
            throw invalid("Observaciones: maximo 1000 caracteres");
        }
        LocalDate date;
        try {
            date = LocalDate.parse(request.scheduledDate());
        } catch (DateTimeParseException exception) {
            throw invalid("Fecha no valida (AAAA-MM-DD)");
        }
        if (date.getYear() < 2000 || date.getYear() > 2100) {
            throw invalid("Fecha fuera de rango (2000-2100)");
        }
        return new Normalized(request.title().trim(), notes, date, request.intervalDays());
    }

    private String validateKey(String key) {
        try {
            if (key == null || !UUID.fromString(key).toString().equals(key)) {
                throw new IllegalArgumentException();
            }
            return key;
        } catch (IllegalArgumentException exception) {
            throw invalid("clientKey UUID obligatorio");
        }
    }

    private ResponseStatusException invalid(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    private Optional<EquipmentSnapshot> lookup(ScheduledMaintenanceEntity item) {
        return parkingClient.findActiveEquipment(item.getParkingId(), item.getEquipmentId());
    }

    private MaintenanceDto toDto(ScheduledMaintenanceEntity item) {
        return toDto(item, lookup(item));
    }

    private MaintenanceDto toDto(ScheduledMaintenanceEntity item, Optional<EquipmentSnapshot> selected) {
        return new MaintenanceDto(item.getId(), item.getParkingId(), item.getEquipmentId(),
                selected.map(EquipmentSnapshot::name).orElse(item.getEquipmentName()),
                item.getTitle(), item.getNotes(), item.getScheduledDate().toString(), item.getIntervalDays(), item.getStatus().name(),
                item.getRevision(), item.getUpdatedAt(), item.getPreviousId(), selected.isEmpty());
    }
}

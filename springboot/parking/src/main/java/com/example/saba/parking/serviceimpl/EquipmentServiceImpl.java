package com.example.saba.parking.serviceimpl;

import com.example.saba.parking.dto.EquipmentDto;
import com.example.saba.parking.dto.EquipmentRequest;
import com.example.saba.parking.exception.InvalidParkingException;
import com.example.saba.parking.exception.ParkingNotFoundException;
import com.example.saba.parking.model.EquipmentEntity;
import com.example.saba.parking.model.ParkingEntity;
import com.example.saba.parking.repository.EquipmentRepository;
import com.example.saba.parking.repository.ParkingRepository;
import com.example.saba.parking.service.EquipmentService;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class EquipmentServiceImpl implements EquipmentService {

    private final EquipmentRepository equipment;
    private final ParkingRepository parkings;
    private static final Set<String> STATUSES = Set.of("operativo", "degradado", "fuera-servicio");

    public EquipmentServiceImpl(EquipmentRepository equipment, ParkingRepository parkings) {
        this.equipment = equipment;
        this.parkings = parkings;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EquipmentDto> list(long parkingId) {
        requireParking(parkingId);
        return equipment.findByParking_IdAndRetiredFalseOrderByNameAscIdAsc(parkingId)
                .stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public EquipmentDto get(long parkingId, long serviceId) {
        return toDto(find(parkingId, serviceId));
    }

    @Override
    public EquipmentDto create(long parkingId, EquipmentRequest request) {
        if (request.revision() != null) {
            throw new InvalidParkingException("POST no admite revision");
        }
        var normalized = validate(request);
        var parking = requireParking(parkingId);
        var entity = new EquipmentEntity(parking, normalized.name(), normalized.type(),
                normalized.detail(), normalized.status(), normalized.problem(), System.currentTimeMillis());
        return toDto(equipment.saveAndFlush(entity));
    }

    @Override
    public EquipmentDto update(long parkingId, long serviceId, EquipmentRequest request) {
        var normalized = validate(request);
        var entity = find(parkingId, serviceId);
        checkRevision(entity, request.revision());
        entity.update(normalized.name(), normalized.type(), normalized.detail(),
                normalized.status(), normalized.problem(), System.currentTimeMillis());
        return toDto(equipment.saveAndFlush(entity));
    }

    @Override
    public void retire(long parkingId, long serviceId, long revision) {
        var entity = find(parkingId, serviceId);
        checkRevision(entity, revision);
        entity.retire(System.currentTimeMillis());
        equipment.saveAndFlush(entity);
    }

    private ParkingEntity requireParking(long parkingId) {
        if (parkingId <= 0) {
            throw new InvalidParkingException("parkingId debe ser positivo");
        }
        return parkings.findById(parkingId).orElseThrow(() -> new ParkingNotFoundException(parkingId));
    }

    private EquipmentEntity find(long parkingId, long serviceId) {
        if (parkingId <= 0 || serviceId <= 0) {
            throw new InvalidParkingException("IDs deben ser positivos");
        }
        return equipment.findByIdAndParking_IdAndRetiredFalse(serviceId, parkingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipo remoto no encontrado"));
    }

    private static void checkRevision(EquipmentEntity entity, Long revision) {
        if (revision == null || revision < 0) {
            throw new InvalidParkingException("revision obligatoria y no negativa");
        }
        if (!Objects.equals(entity.getRevision(), revision)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Equipo modificado; actualice la lista");
        }
    }

    private static EquipmentRequest validate(EquipmentRequest request) {
        if (request == null || request.name() == null || request.name().isBlank()
                || request.name().trim().length() > 150 || request.type() == null
                || request.type().isBlank() || request.type().trim().length() > 100
                || request.status() == null || !STATUSES.contains(request.status())) {
            throw new InvalidParkingException("Nombre, tipo o estado del equipo no valido");
        }
        String detail = request.detail() == null ? "" : request.detail().trim();
        String problem = request.problem() == null ? null : request.problem().trim();
        if (detail.length() > 500 || (problem != null && problem.length() > 500)) {
            throw new InvalidParkingException("Detalle o problema supera 500 caracteres");
        }
        if ("operativo".equals(request.status())) {
            problem = null;
        }
        return new EquipmentRequest(request.name().trim(), request.type().trim(), detail,
                request.status(), problem == null || problem.isBlank() ? null : problem, request.revision());
    }

    private EquipmentDto toDto(EquipmentEntity entity) {
        return new EquipmentDto(entity.getId(), entity.getParking().getId(), entity.getName(),
                entity.getType(), entity.getDetail(), entity.getStatus(), entity.getProblem(),
                entity.getRevision(), entity.getUpdatedAt());
    }
}

package com.example.saba.parking.repository;

import com.example.saba.parking.model.EquipmentEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EquipmentRepository extends JpaRepository<EquipmentEntity, Long> {

    List<EquipmentEntity> findByParking_IdAndRetiredFalseOrderByNameAscIdAsc(long parkingId);

    Optional<EquipmentEntity> findByIdAndParking_IdAndRetiredFalse(long id, long parkingId);
}

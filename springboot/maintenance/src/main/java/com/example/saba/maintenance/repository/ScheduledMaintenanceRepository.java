package com.example.saba.maintenance.repository;

import com.example.saba.maintenance.model.ScheduledMaintenanceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ScheduledMaintenanceRepository extends JpaRepository<ScheduledMaintenanceEntity, Long> {

    List<ScheduledMaintenanceEntity> findByParkingIdAndArchivedFalseOrderByScheduledDateAscIdAsc(long parkingId);

    Optional<ScheduledMaintenanceEntity> findByIdAndParkingIdAndArchivedFalse(long id, long parkingId);

    Optional<ScheduledMaintenanceEntity> findByClientKey(String clientKey);
}

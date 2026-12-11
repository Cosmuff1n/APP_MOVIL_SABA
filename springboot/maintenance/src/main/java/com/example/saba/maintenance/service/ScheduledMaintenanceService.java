package com.example.saba.maintenance.service;

import com.example.saba.maintenance.dto.MaintenanceDto;
import com.example.saba.maintenance.dto.MaintenanceRequest;
import java.util.List;

public interface ScheduledMaintenanceService {

    List<MaintenanceDto> list(long parkingId);

    MaintenanceDto get(long parkingId, long id);

    MaintenanceDto create(long parkingId, MaintenanceRequest request);

    MaintenanceDto update(long parkingId, long id, MaintenanceRequest request);

    MaintenanceDto start(long parkingId, long id, long revision);

    MaintenanceDto complete(long parkingId, long id, long revision);

    MaintenanceDto cancel(long parkingId, long id, long revision);

    void archive(long parkingId, long id, long revision);
}

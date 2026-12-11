package com.example.saba.parking.service;

import com.example.saba.parking.dto.EquipmentDto;
import com.example.saba.parking.dto.EquipmentRequest;
import java.util.List;

public interface EquipmentService {

    List<EquipmentDto> list(long parkingId);

    EquipmentDto get(long parkingId, long serviceId);

    EquipmentDto create(long parkingId, EquipmentRequest request);

    EquipmentDto update(long parkingId, long serviceId, EquipmentRequest request);

    void retire(long parkingId, long serviceId, long revision);
}

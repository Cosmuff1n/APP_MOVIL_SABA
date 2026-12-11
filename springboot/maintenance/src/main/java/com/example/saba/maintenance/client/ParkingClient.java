package com.example.saba.maintenance.client;

import java.util.Optional;
import java.util.Map;

public interface ParkingClient {

    record EquipmentSnapshot(long id, long parkingId, String name) {

    }

    Map<Long, EquipmentSnapshot> listActiveEquipment(long parkingId);

    Optional<EquipmentSnapshot> findActiveEquipment(long parkingId, long serviceId);
}

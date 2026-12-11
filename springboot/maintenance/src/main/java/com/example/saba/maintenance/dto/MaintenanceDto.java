package com.example.saba.maintenance.dto;

public record MaintenanceDto(
        long id, 
        long parkingId, 
        long serviceId, 
        String equipmentName,
        String title, 
        String notes, 
        String scheduledDate, 
        int intervalDays, 
        String status,
        long revision, 
        long updatedAt, 
        long previousId, 
        boolean equipmentRetired) {

}

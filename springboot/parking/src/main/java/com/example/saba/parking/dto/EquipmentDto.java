package com.example.saba.parking.dto;

public record EquipmentDto(
        Long id, 
        Long parkingId, 
        String name, 
        String type,
        String detail, 
        String status, 
        String problem, 
        Long revision, 
        long updatedAt) {

}

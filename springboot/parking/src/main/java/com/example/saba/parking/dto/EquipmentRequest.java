package com.example.saba.parking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * POST sin revision; PUT con revision. La identidad y el parking vienen de la
 * ruta.
 */
public record EquipmentRequest(
        @NotBlank
        @Size(max = 150)
        String name,
        
        @NotBlank
        @Size(max = 100)
        String type,
        
        @Size(max = 500)
        String detail,
        
        @NotBlank
        String status,
        
        @Size(max = 500)
        String problem,
        
        Long revision) {

}

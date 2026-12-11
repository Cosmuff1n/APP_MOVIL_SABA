package com.example.saba.maintenance.dto;

import jakarta.validation.constraints.*;

public record MaintenanceRequest(
        @NotNull
        @Positive
        Long serviceId,
        
        @NotBlank
        @Size(max = 150)
        String title,
        
        @Size(max = 1000)
        String notes,
        
        @NotBlank
        @Pattern(regexp = "[0-9]{4}-[0-9]{2}-[0-9]{2}")
        String scheduledDate,
        
        @NotNull
        @Min(0)
        @Max(365)
        Integer intervalDays,
        
        @Size(max = 36)
        String clientKey,
        
        @PositiveOrZero
        Long revision) {

}

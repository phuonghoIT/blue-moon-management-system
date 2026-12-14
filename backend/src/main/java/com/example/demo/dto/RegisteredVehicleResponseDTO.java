package com.example.demo.dto;

import com.example.demo.entity.VehicleType;

import java.time.LocalDate;

public record RegisteredVehicleResponseDTO(
        Long id,
        Long apartmentId,
        String roomNumber,
        VehicleType vehicleType,
        String plateNumber,
        LocalDate validFrom,
        LocalDate validTo
) {
}

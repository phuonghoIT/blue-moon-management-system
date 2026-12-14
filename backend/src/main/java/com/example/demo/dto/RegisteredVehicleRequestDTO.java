package com.example.demo.dto;

import com.example.demo.entity.VehicleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class RegisteredVehicleRequestDTO {
    @NotNull
    private Long apartmentId;

    @NotNull
    private VehicleType vehicleType;

    @NotBlank
    @Size(max = 20)
    private String plateNumber;

    private LocalDate validFrom;
}

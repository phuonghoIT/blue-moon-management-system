package com.example.demo.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class OwnershipRequestDTO {
    @NotNull
    private Long apartmentId;

    @NotNull
    private Long personId;

    private LocalDate validFrom;
}

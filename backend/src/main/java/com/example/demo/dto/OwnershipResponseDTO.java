package com.example.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OwnershipResponseDTO {
    private Long id;
    private Long personId;
    private String personName;
    private Long apartmentId;
    private String roomNumber;
    private LocalDate validFrom;
    private LocalDate validTo;
    private LocalDateTime createdAt;
}

package com.example.demo.dto;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter

public class FeeConfigResponseDTO {
    private Long id;
    private Integer serviceFee;
    private Integer managementFee;
    private LocalDateTime appliedFrom;
    private LocalDateTime createdAt;
    private String createdBy;

    public FeeConfigResponseDTO() {}

    public FeeConfigResponseDTO(Long id, Integer serviceFee, Integer managementFee,
                                LocalDateTime appliedFrom, LocalDateTime createdAt, String createdBy) {
        this.id = id;
        this.serviceFee = serviceFee;
        this.managementFee = managementFee;
        this.appliedFrom = appliedFrom;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
    }
}
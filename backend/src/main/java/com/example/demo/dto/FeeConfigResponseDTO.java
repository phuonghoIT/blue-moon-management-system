package com.example.demo.dto;

import java.time.LocalDateTime;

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

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Integer getServiceFee() { return serviceFee; }
    public void setServiceFee(Integer serviceFee) { this.serviceFee = serviceFee; }

    public Integer getManagementFee() { return managementFee; }
    public void setManagementFee(Integer managementFee) { this.managementFee = managementFee; }

    public LocalDateTime getAppliedFrom() { return appliedFrom; }
    public void setAppliedFrom(LocalDateTime appliedFrom) { this.appliedFrom = appliedFrom; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
}
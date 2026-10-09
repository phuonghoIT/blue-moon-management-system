package com.example.demo

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "fee_config")
public class FeeConfig {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", updatable = false)
    private Long id;

    @Column(name = "service_fee", nullable = false, updatable = false)
    private Integer serviceFee;

    @Column(name = "management_fee", nullable = false, updatable = false)
    private Integer managementFee;

    @Column(name = "applied_from", nullable = false, updatable = false)
    private LocalDateTime appliedFrom;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "created_by", nullable = false, updatable = false, length = 100)
    private String createdBy;

    // Constructors
    public FeeConfig() {}

    public FeeConfig(Integer serviceFee, Integer managementFee, LocalDateTime appliedFrom, LocalDateTime createdAt, String createdBy) {
        this.serviceFee = serviceFee;
        this.managementFee = managementFee;
        this.appliedFrom = appliedFrom;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
    }

    // Getters only (do tính chất append-only)
    public Long getId() { return id; }
    public Integer getServiceFee() { return serviceFee; }
    public Integer getManagementFee() { return managementFee; }
    public LocalDateTime getAppliedFrom() { return appliedFrom; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getCreatedBy() { return createdBy; }
}
package com.example.demo.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "fee_config_history")
public class FeeConfigHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", updatable = false)
    private Long id;

    @Column(name = "fee_config_id", nullable = false, updatable = false)
    private Long feeConfigId;

    @Column(name = "old_service_fee", updatable = false)
    private Integer oldServiceFee;

    @Column(name = "new_service_fee", nullable = false, updatable = false)
    private Integer newServiceFee;

    @Column(name = "old_management_fee", updatable = false)
    private Integer oldManagementFee;

    @Column(name = "new_management_fee", nullable = false, updatable = false)
    private Integer newManagementFee;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private LocalDateTime changedAt;

    @Column(name = "changed_by", nullable = false, updatable = false, length = 100)
    private String changedBy;

    public FeeConfigHistory() {}

    public FeeConfigHistory(Long feeConfigId, Integer oldServiceFee, Integer newServiceFee, Integer oldManagementFee, Integer newManagementFee, LocalDateTime changedAt, String changedBy) {
        this.feeConfigId = feeConfigId;
        this.oldServiceFee = oldServiceFee;
        this.newServiceFee = newServiceFee;
        this.oldManagementFee = oldManagementFee;
        this.newManagementFee = newManagementFee;
        this.changedAt = changedAt;
        this.changedBy = changedBy;
    }

    // Getters only
    public Long getId() { return id; }
    public Long getFeeConfigId() { return feeConfigId; }
    public Integer getOldServiceFee() { return oldServiceFee; }
    public Integer getNewServiceFee() { return newServiceFee; }
    public Integer getOldManagementFee() { return oldManagementFee; }
    public Integer getNewManagementFee() { return newManagementFee; }
    public LocalDateTime getChangedAt() { return changedAt; }
    public String getChangedBy() { return changedBy; }
}
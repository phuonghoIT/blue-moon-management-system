package com.example.demo.dto;

import java.time.LocalDateTime;

public class FeeConfigHistoryResponseDTO {
    private Long id;
    private Long feeConfigId;
    private Integer oldServiceFee;      // cố tình KHÔNG dùng @JsonInclude(NON_NULL) -> null vẫn trả về trong JSON
    private Integer newServiceFee;
    private Integer oldManagementFee;
    private Integer newManagementFee;
    private LocalDateTime changedAt;
    private String changedBy;

    public FeeConfigHistoryResponseDTO() {}

    public FeeConfigHistoryResponseDTO(Long id, Long feeConfigId,
                                       Integer oldServiceFee, Integer newServiceFee,
                                       Integer oldManagementFee, Integer newManagementFee,
                                       LocalDateTime changedAt, String changedBy) {
        this.id = id;
        this.feeConfigId = feeConfigId;
        this.oldServiceFee = oldServiceFee;
        this.newServiceFee = newServiceFee;
        this.oldManagementFee = oldManagementFee;
        this.newManagementFee = newManagementFee;
        this.changedAt = changedAt;
        this.changedBy = changedBy;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getFeeConfigId() { return feeConfigId; }
    public void setFeeConfigId(Long feeConfigId) { this.feeConfigId = feeConfigId; }

    public Integer getOldServiceFee() { return oldServiceFee; }
    public void setOldServiceFee(Integer oldServiceFee) { this.oldServiceFee = oldServiceFee; }

    public Integer getNewServiceFee() { return newServiceFee; }
    public void setNewServiceFee(Integer newServiceFee) { this.newServiceFee = newServiceFee; }

    public Integer getOldManagementFee() { return oldManagementFee; }
    public void setOldManagementFee(Integer oldManagementFee) { this.oldManagementFee = oldManagementFee; }

    public Integer getNewManagementFee() { return newManagementFee; }
    public void setNewManagementFee(Integer newManagementFee) { this.newManagementFee = newManagementFee; }

    public LocalDateTime getChangedAt() { return changedAt; }
    public void setChangedAt(LocalDateTime changedAt) { this.changedAt = changedAt; }

    public String getChangedBy() { return changedBy; }
    public void setChangedBy(String changedBy) { this.changedBy = changedBy; }
}
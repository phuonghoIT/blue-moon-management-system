package com.example.demo.dto;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter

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

    public FeeConfigHistoryResponseDTO(Long id,
                                       Integer oldServiceFee, Integer newServiceFee,
                                       Integer oldManagementFee, Integer newManagementFee,
                                       LocalDateTime changedAt, String changedBy) {
        this.id = id;
        this.oldServiceFee = oldServiceFee;
        this.newServiceFee = newServiceFee;
        this.oldManagementFee = oldManagementFee;
        this.newManagementFee = newManagementFee;
        this.changedAt = changedAt;
        this.changedBy = changedBy;
    }
}
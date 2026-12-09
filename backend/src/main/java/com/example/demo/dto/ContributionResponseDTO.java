package com.example.demo.dto;

import com.example.demo.entity.ContributionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ContributionResponseDTO {
    private Long id;
    private Long campaignId;
    private Long apartmentId;
    private BigDecimal amount;
    private ContributionStatus status;
    private LocalDateTime createdAt;
}
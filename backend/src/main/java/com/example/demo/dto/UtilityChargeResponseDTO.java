package com.example.demo.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record UtilityChargeResponseDTO(
        Long id,
        Long apartmentId,
        String roomNumber,
        Integer billingYear,
        Integer billingMonth,
        BigDecimal electricityAmount,
        BigDecimal waterAmount,
        BigDecimal internetAmount,
        String providerReference,
        OffsetDateTime updatedAt
) {
}

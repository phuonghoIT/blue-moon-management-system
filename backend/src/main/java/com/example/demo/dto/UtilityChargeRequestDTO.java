package com.example.demo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class UtilityChargeRequestDTO {
    @NotNull
    private Long apartmentId;

    @NotNull
    @Min(2000)
    @Max(2100)
    private Integer billingYear;

    @NotNull
    @Min(1)
    @Max(12)
    private Integer billingMonth;

    @NotNull
    @PositiveOrZero
    private BigDecimal electricityAmount;

    @NotNull
    @PositiveOrZero
    private BigDecimal waterAmount;

    @NotNull
    @PositiveOrZero
    private BigDecimal internetAmount;

    @Size(max = 200)
    private String providerReference;
}

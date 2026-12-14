package com.example.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvoiceLineResponseDTO {

    private Long id;
    private String feeTypeCode;
    private String feeTypeName;
    private Long feeRateId;
    private BigDecimal areaSnapshot;
    private BigDecimal quantitySnapshot;
    private String unitLabelSnapshot;
    private String descriptionSnapshot;
    private String sourceReferenceSnapshot;
    private BigDecimal unitPriceSnapshot;
    private BigDecimal amount;
}

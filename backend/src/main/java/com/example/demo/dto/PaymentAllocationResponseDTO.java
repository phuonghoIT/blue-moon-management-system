package com.example.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentAllocationResponseDTO {

    private Long id;
    private String itemType;
    private Long invoiceId;
    private Integer billingYear;
    private Integer billingMonth;
    private Integer adjustmentSequence;
    private Long contributionId;
    private Long campaignId;
    private String campaignName;
    private BigDecimal amount;
    private List<InvoiceLineResponseDTO> invoiceLines;
}

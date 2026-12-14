package com.example.demo.dto;

import com.example.demo.entity.InvoiceStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvoiceResponseDTO {

    private Long id;
    private Long apartmentId;
    private String roomNumber;
    private Long billedToPersonId;
    private String billedToName;
    private Integer adjustmentSequence;
    private Long adjustmentOfInvoiceId;
    private Integer billingYear;
    private Integer billingMonth;
    private BigDecimal totalAmount;
    private BigDecimal paidAmount;
    private BigDecimal remainingAmount;
    private InvoiceStatus status;
    private OffsetDateTime createdAt;
    private List<InvoiceLineResponseDTO> lines;
}

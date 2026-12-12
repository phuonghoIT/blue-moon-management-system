package com.example.demo.dto;

import com.example.demo.entity.PaymentMethod;
import com.example.demo.entity.PaymentStatus;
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
public class PaymentResponseDTO {

    private Long id;
    private String receiptNumber;
    private Long apartmentId;
    private String roomNumber;
    private String payerName;
    private PaymentMethod paymentMethod;
    private BigDecimal totalAmount;
    private String totalAmountInWords;
    private OffsetDateTime paidAt;
    private Long receivedByUserId;
    private String receivedByName;
    private String note;
    private PaymentStatus status;
    private List<PaymentAllocationResponseDTO> allocations;
}

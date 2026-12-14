package com.example.demo.dto;

import com.example.demo.entity.ContributionStatus;
import com.example.demo.entity.InvoiceStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PayableItemsResponseDTO {

    private Long apartmentId;
    private String roomNumber;
    private String householdHeadName;
    private List<PayableInvoiceDTO> unpaidInvoices;
    private List<PayableContributionDTO> pendingContributions;
    private List<OpenCampaignDTO> openCampaigns;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PayableInvoiceDTO {
        private Long invoiceId;
        private Integer billingYear;
        private Integer billingMonth;
        private Integer adjustmentSequence;
        private BigDecimal totalAmount;
        private BigDecimal paidAmount;
        private BigDecimal remainingAmount;
        private InvoiceStatus status;
        private List<InvoiceLineResponseDTO> lines;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PayableContributionDTO {
        private Long contributionId;
        private Long campaignId;
        private String campaignName;
        private BigDecimal pledgedAmount;
        private BigDecimal paidAmount;
        private BigDecimal remainingAmount;
        private ContributionStatus status;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OpenCampaignDTO {
        private Long campaignId;
        private String name;
        private String description;
        private BigDecimal suggestedAmount;
        private LocalDate startDate;
        private LocalDate endDate;
    }
}

package com.example.demo.service;

import com.example.demo.dto.FinancialReportResponseDTO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FinancialReportPdfServiceTest {

    private final FinancialReportService financialReportService = mock(FinancialReportService.class);
    private final FinancialReportPdfService pdfService = new FinancialReportPdfService(financialReportService);

    @Test
    void exportsFinancialReportPdfForRequestedDateRange() {
        LocalDate fromDate = LocalDate.of(2026, 12, 1);
        LocalDate toDate = LocalDate.of(2026, 12, 14);
        when(financialReportService.getReport(fromDate, toDate)).thenReturn(FinancialReportResponseDTO.builder()
                .fromDate(fromDate)
                .toDate(toDate)
                .totalIncome(new BigDecimal("1250000"))
                .totalExpenses(new BigDecimal("450000"))
                .netAmount(new BigDecimal("800000"))
                .receiptCount(8)
                .expenseCount(3)
                .build());

        byte[] pdf = pdfService.exportReport(fromDate, toDate);

        assertThat(new String(pdf, 0, 4)).isEqualTo("%PDF");
        verify(financialReportService).getReport(fromDate, toDate);
    }
}

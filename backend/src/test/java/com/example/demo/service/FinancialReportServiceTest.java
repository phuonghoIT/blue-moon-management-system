package com.example.demo.service;

import com.example.demo.repository.ExpenseRepository;
import com.example.demo.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FinancialReportServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private ExpenseRepository expenseRepository;

    @InjectMocks
    private FinancialReportService financialReportService;

    @Test
    void reportReturnsIncomeExpensesAndNetForPeriod() {
        when(paymentRepository.sumConfirmedAmountBetween(any(), any())).thenReturn(new BigDecimal("1250000.00"));
        when(paymentRepository.countConfirmedBetween(any(), any())).thenReturn(8L);
        when(expenseRepository.sumBetween(any(), any())).thenReturn(new BigDecimal("450000.00"));
        when(expenseRepository.countBetween(any(), any())).thenReturn(3L);

        var result = financialReportService.getReport(
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));

        assertThat(result.getTotalIncome()).isEqualByComparingTo("1250000");
        assertThat(result.getTotalExpenses()).isEqualByComparingTo("450000");
        assertThat(result.getNetAmount()).isEqualByComparingTo("800000");
        assertThat(result.getReceiptCount()).isEqualTo(8);
        assertThat(result.getExpenseCount()).isEqualTo(3);
    }

    @Test
    void rejectsReversedDateRangeBeforeQuerying() {
        assertThatThrownBy(() -> financialReportService.getReport(
                LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 1)))
                .isInstanceOf(ResponseStatusException.class);

        verify(paymentRepository, never()).sumConfirmedAmountBetween(any(), any());
    }
}
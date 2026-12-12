package com.example.demo.service;

import com.example.demo.config.TimeConfig;
import com.example.demo.dto.FinancialReportResponseDTO;
import com.example.demo.repository.ExpenseRepository;
import com.example.demo.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class FinancialReportService {

    private final PaymentRepository paymentRepository;
    private final ExpenseRepository expenseRepository;

    @Transactional(readOnly = true)
    public FinancialReportResponseDTO getReport(LocalDate fromDate, LocalDate toDate) {
        if (fromDate == null || toDate == null || fromDate.isAfter(toDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cần cung cấp khoảng ngày hợp lệ, fromDate phải nhỏ hơn hoặc bằng toDate");
        }

        var from = fromDate.atStartOfDay(TimeConfig.ZONE).toOffsetDateTime();
        var toExclusive = toDate.plusDays(1).atStartOfDay(TimeConfig.ZONE).toOffsetDateTime();
        BigDecimal income = paymentRepository.sumConfirmedAmountBetween(from, toExclusive);
        BigDecimal expenses = expenseRepository.sumBetween(fromDate, toDate);

        return FinancialReportResponseDTO.builder()
                .fromDate(fromDate)
                .toDate(toDate)
                .totalIncome(income != null ? income : BigDecimal.ZERO)
                .totalExpenses(expenses != null ? expenses : BigDecimal.ZERO)
                .netAmount((income != null ? income : BigDecimal.ZERO)
                        .subtract(expenses != null ? expenses : BigDecimal.ZERO))
                .receiptCount(paymentRepository.countConfirmedBetween(from, toExclusive))
                .expenseCount(expenseRepository.countBetween(fromDate, toDate))
                .build();
    }
}
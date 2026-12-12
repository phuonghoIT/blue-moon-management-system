package com.example.demo.service;

import com.example.demo.dto.ExpenseRequestDTO;
import com.example.demo.dto.ExpenseResponseDTO;
import com.example.demo.dto.PageResponse;
import com.example.demo.entity.AuditLog;
import com.example.demo.entity.Expense;
import com.example.demo.repository.AuditLogRepository;
import com.example.demo.repository.ExpenseRepository;
import com.example.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final Clock clock;

    @Transactional
    public ExpenseResponseDTO create(ExpenseRequestDTO request, String actorUsername) {
        var actor = userRepository.findByUsername(actorUsername)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Tài khoản không hợp lệ"));
        OffsetDateTime now = OffsetDateTime.now(clock);
        Expense expense = Expense.builder()
                .category(request.getCategory().trim())
                .description(request.getDescription() == null ? null : request.getDescription().trim())
                .amount(request.getAmount())
                .expenseDate(request.getExpenseDate())
                .recordedBy(actor)
                .createdAt(now)
                .build();
        Expense saved = expenseRepository.save(expense);

        Map<String, Object> values = new LinkedHashMap<>();
        values.put("category", saved.getCategory());
        values.put("description", saved.getDescription());
        values.put("amount", saved.getAmount());
        values.put("expenseDate", saved.getExpenseDate().toString());
        values.put("actorUsername", actorUsername);
        auditLogRepository.save(AuditLog.builder()
                .actorUserId(actor.getId())
                .entityType("EXPENSE")
                .entityId(saved.getId())
                .action(AuditLog.ACTION_CREATE)
                .newValues(values)
                .createdAt(now)
                .build());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<ExpenseResponseDTO> getExpenses(java.time.LocalDate fromDate,
                                                        java.time.LocalDate toDate,
                                                        int page,
                                                        int size) {
        validateDateRange(fromDate, toDate);
        Page<Expense> result = expenseRepository.findFiltered(fromDate, toDate, PageRequest.of(page, size));
        List<ExpenseResponseDTO> content = result.getContent().stream().map(this::toResponse).toList();
        return new PageResponse<>(content, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    private void validateDateRange(java.time.LocalDate fromDate, java.time.LocalDate toDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "fromDate phải nhỏ hơn hoặc bằng toDate");
        }
    }

    private ExpenseResponseDTO toResponse(Expense expense) {
        return ExpenseResponseDTO.builder()
                .id(expense.getId())
                .category(expense.getCategory())
                .description(expense.getDescription())
                .amount(expense.getAmount())
                .expenseDate(expense.getExpenseDate())
                .recordedBy(expense.getRecordedBy().getUsername())
                .createdAt(expense.getCreatedAt())
                .build();
    }
}
package com.example.demo.service;

import com.example.demo.dto.UtilityChargeRequestDTO;
import com.example.demo.dto.UtilityChargeResponseDTO;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.AuditLog;
import com.example.demo.entity.UtilityCharge;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.AuditLogRepository;
import com.example.demo.repository.UtilityChargeRepository;
import com.example.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UtilityChargeService {

    private static final String ENTITY_TYPE = "UTILITY_CHARGE";
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final UtilityChargeRepository chargeRepository;
    private final ApartmentRepository apartmentRepository;
    private final InvoiceService invoiceService;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;

    @Transactional(readOnly = true)
    public UtilityChargeResponseDTO get(Long apartmentId, int year, int month) {
        UtilityCharge charge = chargeRepository
                .findByApartment_IdAndBillingYearAndBillingMonth(apartmentId, year, month)
                .orElseGet(() -> {
                    Apartment apartment = apartmentRepository.findById(apartmentId)
                            .orElseThrow(() -> new ResponseStatusException(
                                    HttpStatus.NOT_FOUND, "Không tìm thấy căn hộ"));
                    return UtilityCharge.builder()
                            .apartment(apartment)
                            .billingYear(year)
                            .billingMonth(month)
                            .electricityAmount(BigDecimal.ZERO)
                            .waterAmount(BigDecimal.ZERO)
                            .internetAmount(BigDecimal.ZERO)
                            .build();
                });
        return toResponse(charge);
    }

    @Transactional
    public UtilityChargeResponseDTO save(UtilityChargeRequestDTO request, String actor) {
        Apartment apartment = apartmentRepository.findById(request.getApartmentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy căn hộ"));
        UtilityCharge charge = chargeRepository
                .findByApartment_IdAndBillingYearAndBillingMonth(
                        request.getApartmentId(), request.getBillingYear(), request.getBillingMonth())
                .orElseGet(() -> UtilityCharge.builder()
                        .apartment(apartment)
                        .billingYear(request.getBillingYear())
                        .billingMonth(request.getBillingMonth())
                        .build());

        boolean isCreate = charge.getId() == null;
        Map<String, Object> oldValues = isCreate ? null : values(charge);
        Long actorId = userRepository.findByUsername(actor).map(user -> user.getId()).orElse(null);
        charge.setElectricityAmount(request.getElectricityAmount());
        charge.setWaterAmount(request.getWaterAmount());
        charge.setInternetAmount(request.getInternetAmount());
        charge.setProviderReference(request.getProviderReference() == null
                ? null : request.getProviderReference().trim());
        charge.setRecordedByUserId(actorId);

        UtilityCharge saved;
        try {
            saved = chargeRepository.saveAndFlush(charge);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Khoản tiện ích của căn hộ và kỳ thu này vừa được cập nhật ở thao tác khác");
        }
        invoiceService.syncUtilityCharges(saved, actor);
        auditLogRepository.save(AuditLog.builder()
                .actorUserId(actorId)
                .entityType(ENTITY_TYPE)
                .entityId(saved.getId())
                .action(isCreate ? AuditLog.ACTION_CREATE : AuditLog.ACTION_UPDATE)
                .oldValues(oldValues)
                .newValues(values(saved))
                .createdAt(OffsetDateTime.now(ZONE))
                .build());
        return toResponse(saved);
    }

    private UtilityChargeResponseDTO toResponse(UtilityCharge charge) {
        return new UtilityChargeResponseDTO(
                charge.getId(),
                charge.getApartment().getId(),
                charge.getApartment().getRoomNumber(),
                charge.getBillingYear(),
                charge.getBillingMonth(),
                charge.getElectricityAmount(),
                charge.getWaterAmount(),
                charge.getInternetAmount(),
                charge.getProviderReference(),
                charge.getUpdatedAt());
    }

    private Map<String, Object> values(UtilityCharge charge) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("apartmentId", charge.getApartment().getId());
        values.put("billingYear", charge.getBillingYear());
        values.put("billingMonth", charge.getBillingMonth());
        values.put("electricityAmount", charge.getElectricityAmount());
        values.put("waterAmount", charge.getWaterAmount());
        values.put("internetAmount", charge.getInternetAmount());
        values.put("providerReference", charge.getProviderReference());
        return values;
    }
}

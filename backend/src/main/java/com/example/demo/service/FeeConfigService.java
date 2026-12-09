package com.example.demo.service;

import com.example.demo.dto.*;
import com.example.demo.entity.AuditLog;
import com.example.demo.entity.FeeRate;
import com.example.demo.entity.FeeType;
import com.example.demo.exception.FeeConfigNotFoundException;
import com.example.demo.exception.FeeConfigUnchangedException;
import com.example.demo.repository.AuditLogRepository;
import com.example.demo.repository.FeeRateRepository;
import com.example.demo.repository.FeeTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@Service
public class FeeConfigService {
    private static final ZoneId ZONE_HCM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String ENTITY_TYPE_FEE_RATE = "FEE_RATE";
    private static final List<String> REQUIRED_FEE_CODES = List.of(
            FeeType.CODE_SERVICE_FEE,
            FeeType.CODE_MANAGEMENT_FEE
    );

    private final FeeRateRepository feeRateRepo;
    private final FeeTypeRepository feeTypeRepo;
    private final AuditLogRepository auditLogRepo;
    private final Clock clock;

    public FeeConfigService(FeeRateRepository feeRateRepo,
                            FeeTypeRepository feeTypeRepo,
                            AuditLogRepository auditLogRepo,
                            Clock clock) {
        this.feeRateRepo = feeRateRepo;
        this.feeTypeRepo = feeTypeRepo;
        this.auditLogRepo = auditLogRepo;
        this.clock = clock;
    }

    @Transactional(readOnly=true)
    public FeeConfigResponseDTO getCurrent() {
        LocalDate today = LocalDate.now(clock.withZone(ZONE_HCM));

        // Query đã ORDER BY effectiveFrom DESC nên bản ghi đầu tiên gặp của mỗi code là bản mới nhất
        List<FeeRate> activeRates = feeRateRepo.findEffectiveRatesOn(REQUIRED_FEE_CODES, today);

        FeeRate serviceRate = null;
        FeeRate managementRate = null;

        for (FeeRate rate : activeRates) {
            String code = rate.getFeeType().getCode();
            if (FeeType.CODE_SERVICE_FEE.equals(code) && serviceRate == null) {
                serviceRate = rate;
            } else if (FeeType.CODE_MANAGEMENT_FEE.equals(code) && managementRate == null) {
                managementRate = rate;
            }
        }

        // Thiếu một trong hai loại phí đang có hiệu lực -> trả 404
        if (serviceRate == null || managementRate == null) {
            throw new FeeConfigNotFoundException("Chưa có đủ cấu hình phí dịch vụ và phí quản lý đang có hiệu lực");
        }

        // Ngày áp dụng chung của bộ cấu hình hiện tại = mốc hiệu lực gần nhất giữa 2 loại phí
        LocalDate appliedFrom = serviceRate.getEffectiveFrom().isAfter(managementRate.getEffectiveFrom())
                ? serviceRate.getEffectiveFrom()
                : managementRate.getEffectiveFrom();

        return new FeeConfigResponseDTO(
                Math.max(serviceRate.getId(), managementRate.getId()),
                serviceRate.getRatePerM2().intValueExact(),
                managementRate.getRatePerM2().intValueExact(),
                appliedFrom.atStartOfDay(),
                null, // bảng fee_rates không lưu created_at
                null  // bảng fee_rates không lưu created_by
        );
    }

    @Transactional
    public FeeConfigResponseDTO create(FeeConfigRequestDTO req, Long actorUserId, String actorUsername) {
        // 1. Khóa advisory theo transaction trước khi đọc dữ liệu
        feeRateRepo.lockForWrite();

        // 2. Lấy khoảng đang mở (effective_to IS NULL) của từng loại phí
        FeeRate openServiceRate = feeRateRepo.findOpenRate(FeeType.CODE_SERVICE_FEE).orElse(null);
        FeeRate openManagementRate = feeRateRepo.findOpenRate(FeeType.CODE_MANAGEMENT_FEE).orElse(null);

        BigDecimal newServiceFee = BigDecimal.valueOf(req.getServiceFee()).setScale(2, RoundingMode.UNNECESSARY);
        BigDecimal newManagementFee = BigDecimal.valueOf(req.getManagementFee()).setScale(2, RoundingMode.UNNECESSARY);

        // Nếu cả hai giá trị trùng với khoảng đang mở hiện tại -> trả 409
        boolean serviceUnchanged = openServiceRate != null
                && openServiceRate.getRatePerM2().compareTo(newServiceFee) == 0;
        boolean managementUnchanged = openManagementRate != null
                && openManagementRate.getRatePerM2().compareTo(newManagementFee) == 0;

        if (serviceUnchanged && managementUnchanged) {
            throw new FeeConfigUnchangedException("Đơn giá mới trùng với cấu hình hiện có, không có gì thay đổi");
        }

        // 3. F = ngày 01 tháng sau theo múi giờ Asia/Ho_Chi_Minh
        Clock hcmClock = clock.withZone(ZONE_HCM);
        OffsetDateTime now = OffsetDateTime.now(hcmClock);
        LocalDate effectiveFrom = now.toLocalDate().withDayOfMonth(1).plusMonths(1);

        // Lưu snapshot giá trị cũ trước khi biến đổi entity để ghi audit_logs
        Map<String, Object> oldValues = buildAuditValues(openServiceRate, openManagementRate);

        // 4. Cập nhật tại chỗ nếu khoảng mở đã bắt đầu từ F; ngược lại đóng khoảng cũ tại F - 1 ngày và thêm dòng mới
        // Chỉ xử lý loại phí thực sự thay đổi; loại phí không đổi thì giữ nguyên bản hiện tại
        UpsertResult serviceResult = serviceUnchanged
                ? new UpsertResult(openServiceRate, false)
                : upsertFeeRate(FeeType.CODE_SERVICE_FEE, openServiceRate, newServiceFee, effectiveFrom);

        UpsertResult managementResult = managementUnchanged
                ? new UpsertResult(openManagementRate, false)
                : upsertFeeRate(FeeType.CODE_MANAGEMENT_FEE, openManagementRate, newManagementFee, effectiveFrom);

        FeeRate finalServiceRate = serviceResult.rate();
        FeeRate finalManagementRate = managementResult.rate();

        // Nếu không có dòng mới nào được thêm (chỉ cập nhật tại chỗ bản chờ hiệu lực) -> action = UPDATE
        boolean hasNewRow = serviceResult.insertedNewRow() || managementResult.insertedNewRow();
        String auditAction = hasNewRow ? AuditLog.ACTION_CREATE : AuditLog.ACTION_UPDATE;

        // 5. Ghi audit_logs trong cùng transaction
        // 5. Ghi audit_logs trong cùng transaction
        Map<String, Object> newValues = buildAuditValues(finalServiceRate, finalManagementRate);
        if (actorUsername != null && !actorUsername.isBlank()) {
            newValues.put("actorUsername", actorUsername);
        }

        AuditLog auditLog = AuditLog.builder()
                .actorUserId(actorUserId)
                .entityType(ENTITY_TYPE_FEE_RATE)
                .entityId(null)
                .action(auditAction)
                .oldValues(oldValues)
                .newValues(newValues)
                .createdAt(now)
                .build();
        auditLogRepo.save(auditLog);

        return new FeeConfigResponseDTO(
                Math.max(finalServiceRate.getId(), finalManagementRate.getId()),
                finalServiceRate.getRatePerM2().intValueExact(),
                finalManagementRate.getRatePerM2().intValueExact(),
                effectiveFrom.atStartOfDay(),
                now.toLocalDateTime(),
                actorUsername
        );
    }

    private record UpsertResult(FeeRate rate, boolean insertedNewRow) {}

    private UpsertResult upsertFeeRate(String feeTypeCode,
                                       FeeRate openRate,
                                       BigDecimal newRatePerM2,
                                       LocalDate effectiveFrom) {
        if (openRate != null) {
            if (openRate.getEffectiveFrom().equals(effectiveFrom)) {
                openRate.setRatePerM2(newRatePerM2);
                return new UpsertResult(feeRateRepo.save(openRate), false);
            }
            openRate.setEffectiveTo(effectiveFrom.minusDays(1));
            feeRateRepo.saveAndFlush(openRate);
        }

        FeeType feeType = (openRate != null)
                ? openRate.getFeeType()
                : feeTypeRepo.findByCode(feeTypeCode)
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy loại phí: " + feeTypeCode));

        FeeRate newRate = FeeRate.builder()
                .feeType(feeType)
                .ratePerM2(newRatePerM2)
                .effectiveFrom(effectiveFrom)
                .effectiveTo(null)
                .build();
        return new UpsertResult(feeRateRepo.save(newRate), true);
    }

    private Map<String, Object> buildAuditValues(FeeRate serviceRate, FeeRate managementRate) {
        // Dùng LinkedHashMap thay vì Map.of() để không bị NullPointerException khi chưa có bản ghi cũ
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("serviceFee", serviceRate != null ? serviceRate.getRatePerM2() : null);
        values.put("serviceEffectiveFrom", serviceRate != null ? serviceRate.getEffectiveFrom().toString() : null);
        values.put("managementFee", managementRate != null ? managementRate.getRatePerM2() : null);
        values.put("managementEffectiveFrom", managementRate != null ? managementRate.getEffectiveFrom().toString() : null);
        return values;
    }

    @Transactional(readOnly = true)
    public PageResponse<FeeConfigHistoryResponseDTO> getHistory(int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        Page<AuditLog> pageResult = auditLogRepo.findByEntityType(ENTITY_TYPE_FEE_RATE, pageRequest);

        List<FeeConfigHistoryResponseDTO> dtoList = pageResult.getContent().stream()
                .map(this::mapAuditLogToHistoryDTO)
                .toList();

        return new PageResponse<>(dtoList, page, size, pageResult.getTotalElements(), pageResult.getTotalPages());
    }

    private FeeConfigHistoryResponseDTO mapAuditLogToHistoryDTO(AuditLog log) {
        Map<String, Object> oldVals = log.getOldValues();
        Map<String, Object> newVals = log.getNewValues();

        String changedBy = extractString(newVals, "actorUsername");
        if (changedBy == null && log.getActorUserId() != null) {
            changedBy = String.valueOf(log.getActorUserId());
        }

        return new FeeConfigHistoryResponseDTO(
                log.getId(),
                extractInteger(oldVals, "serviceFee"),
                extractInteger(newVals, "serviceFee"),
                extractInteger(oldVals, "managementFee"),
                extractInteger(newVals, "managementFee"),
                log.getCreatedAt() != null ? log.getCreatedAt().atZoneSameInstant(ZONE_HCM).toLocalDateTime() : null,
                changedBy
        );
    }

    private Integer extractInteger(Map<String, Object> map, String key) {
        if (map == null || map.get(key) == null) return null;
        Object val = map.get(key);
        return (val instanceof Number number) ? number.intValue() : new BigDecimal(val.toString()).intValue();
    }

    private String extractString(Map<String, Object> map, String key) {
        return (map == null || map.get(key) == null) ? null : map.get(key).toString();
    }
}
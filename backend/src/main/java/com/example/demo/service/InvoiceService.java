package com.example.demo.service;

import com.example.demo.config.TimeConfig;
import com.example.demo.dto.GenerateInvoicesRequestDTO;
import com.example.demo.dto.GenerateInvoicesResponseDTO;
import com.example.demo.dto.InvoiceLineResponseDTO;
import com.example.demo.dto.InvoiceResponseDTO;
import com.example.demo.dto.PageResponse;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.AuditLog;
import com.example.demo.entity.FeeRate;
import com.example.demo.entity.FeeType;
import com.example.demo.entity.Invoice;
import com.example.demo.entity.InvoiceLine;
import com.example.demo.entity.InvoiceStatus;
import com.example.demo.entity.ApartmentOwnership;
import com.example.demo.entity.RegisteredVehicle;
import com.example.demo.entity.ResidenceStatus;
import com.example.demo.entity.UtilityCharge;
import com.example.demo.entity.VehicleType;
import com.example.demo.entity.User;
import com.example.demo.exception.FeeConfigNotFoundException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ApartmentOwnershipRepository;
import com.example.demo.repository.AuditLogRepository;
import com.example.demo.repository.FeeRateRepository;
import com.example.demo.repository.FeeTypeRepository;
import com.example.demo.repository.InvoiceLineRepository;
import com.example.demo.repository.InvoiceRepository;
import com.example.demo.repository.PaymentAllocationRepository;
import com.example.demo.repository.PaymentRepository;
import com.example.demo.repository.RegisteredVehicleRepository;
import com.example.demo.repository.ResidentRepository;
import com.example.demo.repository.UtilityChargeRepository;
import com.example.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InvoiceService {

    private static final String ENTITY_TYPE_INVOICE_BATCH = "INVOICE_BATCH";
    private static final List<String> REQUIRED_FEE_CODES = List.of(
            FeeType.CODE_SERVICE_FEE,
            FeeType.CODE_MANAGEMENT_FEE
    );
    private static final BigDecimal MOTORCYCLE_MONTHLY_RATE = new BigDecimal("70000.00");
    private static final BigDecimal CAR_MONTHLY_RATE = new BigDecimal("1200000.00");

    private final InvoiceRepository invoiceRepository;
    private final InvoiceLineRepository invoiceLineRepository;
    private final PaymentAllocationRepository paymentAllocationRepository;
    private final ApartmentOwnershipRepository apartmentOwnershipRepository;
    private final FeeRateRepository feeRateRepository;
    private final FeeTypeRepository feeTypeRepository;
    private final RegisteredVehicleRepository registeredVehicleRepository;
    private final UtilityChargeRepository utilityChargeRepository;
    private final PaymentRepository paymentRepository;
    private final ResidentRepository residentRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final Clock clock;

    @Transactional
    public GenerateInvoicesResponseDTO generateInvoices(GenerateInvoicesRequestDTO request, String actorUsername) {
        User actorUser = userRepository.findByUsername(actorUsername)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Tài khoản không hợp lệ"));

        int year = request.getBillingYear();
        int month = request.getBillingMonth();

        Clock hcmClock = clock.withZone(TimeConfig.ZONE);
        YearMonth requestedPeriod = YearMonth.of(year, month);
        YearMonth maxAllowedPeriod = YearMonth.now(hcmClock).plusMonths(1);
        if (requestedPeriod.isAfter(maxAllowedPeriod)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Không thể lập bảng kê cho kỳ thu vượt quá tháng kế tiếp");
        }

        // Khóa advisory theo kỳ thu để chống trùng lặp khi có request đồng thời
        invoiceRepository.lockForBillingPeriod(year, month);

        if (invoiceRepository.existsByBillingYearAndBillingMonthAndAdjustmentSequence(year, month, 0)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    String.format("Bảng kê phí tháng %02d/%d đã được tạo trước đó", month, year));
        }

        LocalDate billingDate = LocalDate.of(year, month, 1);
        List<FeeRate> effectiveRates = feeRateRepository.findEffectiveRatesOn(REQUIRED_FEE_CODES, billingDate);

        FeeRate serviceRate = findActiveRate(effectiveRates, FeeType.CODE_SERVICE_FEE);
        FeeRate managementRate = findActiveRate(effectiveRates, FeeType.CODE_MANAGEMENT_FEE);

        if (serviceRate == null || managementRate == null) {
            throw new FeeConfigNotFoundException(
                    String.format("Chưa có đủ biểu phí dịch vụ và phí quản lý có hiệu lực tại tháng %02d/%d",
                            month, year));
        }

        // Chủ sở hữu tại ngày đầu kỳ là người chịu phí; căn EMPTY vẫn được tính nếu còn chủ.
        List<ApartmentOwnership> billableOwners =
                apartmentOwnershipRepository.findBillableOwnersAt(billingDate);

        if (billableOwners.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Chưa có căn hộ có chủ sở hữu và diện tích hợp lệ để lập bảng kê");
        }

        YearMonth billingPeriod = YearMonth.of(year, month);
        Map<Long, List<RegisteredVehicle>> vehiclesByApartment = registeredVehicleRepository
                .findOverlappingPeriod(billingPeriod.atDay(1), billingPeriod.atEndOfMonth())
                .stream()
                .collect(Collectors.groupingBy(vehicle -> vehicle.getApartment().getId()));
        Map<Long, UtilityCharge> utilityChargesByApartment = utilityChargeRepository
                .findByBillingYearAndBillingMonthOrderByApartment_RoomNumberAsc(year, month)
                .stream()
                .collect(Collectors.toMap(
                        charge -> charge.getApartment().getId(),
                        Function.identity(),
                        (first, ignored) -> first));

        FeeType electricityFeeType = findOrCreateFeeType(FeeType.CODE_ELECTRICITY, "Tiền điện");
        FeeType waterFeeType = findOrCreateFeeType(FeeType.CODE_WATER, "Tiền nước");
        FeeType internetFeeType = findOrCreateFeeType(FeeType.CODE_INTERNET, "Tiền internet");

        OffsetDateTime now = OffsetDateTime.now(hcmClock);
        List<Invoice> invoicesToSave = new ArrayList<>(billableOwners.size());
        BigDecimal totalPeriodAmount = BigDecimal.ZERO;

        for (ApartmentOwnership ownership : billableOwners) {
            Apartment apartment = ownership.getApartment();
            Invoice invoice = buildInvoiceForApartment(
                    apartment, ownership, serviceRate, managementRate, year, month, now);
            Map<String, RegisteredVehicle> distinctVehicles = new LinkedHashMap<>();
            for (RegisteredVehicle vehicle : vehiclesByApartment.getOrDefault(apartment.getId(), List.of())) {
                String key = vehicle.getVehicleType().name() + ":" + vehicle.getPlateNumber().toUpperCase();
                distinctVehicles.putIfAbsent(key, vehicle);
            }
            for (RegisteredVehicle vehicle : distinctVehicles.values()) {
                invoice.addLine(buildVehicleLine(vehicle));
            }

            UtilityCharge utilityCharge = utilityChargesByApartment.get(apartment.getId());
            invoice.addLine(buildDirectAmountLine(
                    electricityFeeType,
                    utilityCharge == null ? BigDecimal.ZERO : utilityCharge.getElectricityAmount(),
                    "Tiền điện theo thông báo nhà cung cấp"));
            invoice.addLine(buildDirectAmountLine(
                    waterFeeType,
                    utilityCharge == null ? BigDecimal.ZERO : utilityCharge.getWaterAmount(),
                    "Tiền nước theo thông báo nhà cung cấp"));
            invoice.addLine(buildDirectAmountLine(
                    internetFeeType,
                    utilityCharge == null ? BigDecimal.ZERO : utilityCharge.getInternetAmount(),
                    "Tiền internet theo thông báo nhà cung cấp"));

            invoicesToSave.add(invoice);
            for (InvoiceLine line : invoice.getLines()) {
                totalPeriodAmount = totalPeriodAmount.add(line.getAmount());
            }
        }

        try {
            invoiceRepository.saveAll(invoicesToSave);
            invoiceRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    String.format("Bảng kê phí tháng %02d/%d đã tồn tại hoặc bị trùng dữ liệu", month, year));
        }

        Map<String, Object> auditValues = new LinkedHashMap<>();
        auditValues.put("billingYear", year);
        auditValues.put("billingMonth", month);
        auditValues.put("totalInvoicesCreated", invoicesToSave.size());
        auditValues.put("totalAmount", totalPeriodAmount);
        auditValues.put("serviceRateId", serviceRate.getId());
        auditValues.put("serviceUnitPrice", serviceRate.getRatePerM2());
        auditValues.put("managementRateId", managementRate.getId());
        auditValues.put("managementUnitPrice", managementRate.getRatePerM2());
        auditValues.put("actorUsername", actorUsername);

        AuditLog auditLog = AuditLog.builder()
                .actorUserId(actorUser.getId())
                .entityType(ENTITY_TYPE_INVOICE_BATCH)
                .entityId(null)
                .action(AuditLog.ACTION_CREATE)
                .oldValues(null)
                .newValues(auditValues)
                .createdAt(now)
                .build();
        auditLogRepository.save(auditLog);

        return GenerateInvoicesResponseDTO.builder()
                .billingYear(year)
                .billingMonth(month)
                .totalInvoicesCreated(invoicesToSave.size())
                .totalAmount(totalPeriodAmount)
                .createdAt(now)
                .build();
    }

    @Transactional
    public void addVehicleRegistrationCharge(RegisteredVehicle vehicle, String actorUsername) {
        LocalDate validFrom = vehicle.getValidFrom();
        YearMonth vehiclePeriod = YearMonth.from(validFrom);
        LocalDate periodStart = vehiclePeriod.atDay(1);
        LocalDate periodEnd = vehiclePeriod.atEndOfMonth();
        if (validFrom.isAfter(periodEnd)
                || (vehicle.getValidTo() != null && vehicle.getValidTo().isBefore(periodStart))) {
            return;
        }

        Long apartmentId = vehicle.getApartment().getId();
        invoiceRepository.lockForBillingPeriod(vehiclePeriod.getYear(), vehiclePeriod.getMonthValue());
        paymentRepository.lockForApartment(apartmentId);

        Invoice standardInvoice = invoiceRepository
                .findByApartment_IdAndBillingYearAndBillingMonthAndAdjustmentSequence(
                        apartmentId, vehiclePeriod.getYear(), vehiclePeriod.getMonthValue(), 0)
                .orElse(null);
        if (standardInvoice == null) {
            // The invoice batch has not been generated yet; normal generation will include this vehicle.
            return;
        }

        List<Invoice> periodInvoices = new ArrayList<>();
        periodInvoices.add(standardInvoice);
        periodInvoices.addAll(invoiceRepository
                .findByApartment_IdAndBillingYearAndBillingMonthAndAdjustmentSequenceGreaterThanOrderByAdjustmentSequenceDesc(
                        apartmentId, vehiclePeriod.getYear(), vehiclePeriod.getMonthValue(), 0));
        String vehicleReference = vehicleReference(vehicle.getPlateNumber());
        boolean alreadyCharged = periodInvoices.stream()
                .flatMap(invoice -> invoice.getLines().stream())
                .anyMatch(line -> vehicleReference.equals(line.getSourceReferenceSnapshot()));
        if (alreadyCharged) {
            return;
        }

        Invoice targetInvoice = findOpenInvoiceForAdjustment(periodInvoices);
        if (targetInvoice == null) {
            int nextSequence = invoiceRepository.findMaxAdjustmentSequence(
                    apartmentId, vehiclePeriod.getYear(), vehiclePeriod.getMonthValue()) + 1;
            targetInvoice = Invoice.builder()
                    .apartment(standardInvoice.getApartment())
                    .billedToPersonId(standardInvoice.getBilledToPersonId())
                    .billedToNameSnapshot(standardInvoice.getBilledToNameSnapshot())
                    .billingYear(vehiclePeriod.getYear())
                    .billingMonth(vehiclePeriod.getMonthValue())
                    .adjustmentSequence(nextSequence)
                    .adjustmentOfInvoiceId(standardInvoice.getId())
                    .createdAt(OffsetDateTime.now(clock.withZone(TimeConfig.ZONE)))
                    .build();
        }

        InvoiceLine line = buildVehicleLine(vehicle);
        targetInvoice.addLine(line);

        if (targetInvoice.getId() == null) {
            invoiceRepository.save(targetInvoice);
        } else {
            invoiceLineRepository.save(line);
        }

        Long actorId = userRepository.findByUsername(actorUsername).map(User::getId).orElse(null);
        Map<String, Object> newValues = new LinkedHashMap<>();
        newValues.put("invoiceId", targetInvoice.getId());
        newValues.put("adjustmentSequence", targetInvoice.getAdjustmentSequence());
        newValues.put("apartmentId", apartmentId);
        newValues.put("billingYear", vehiclePeriod.getYear());
        newValues.put("billingMonth", vehiclePeriod.getMonthValue());
        newValues.put("vehicleId", vehicle.getId());
        newValues.put("vehicleType", vehicle.getVehicleType().name());
        newValues.put("plateNumber", vehicle.getPlateNumber());
        newValues.put("amount", line.getAmount());
        auditLogRepository.save(AuditLog.builder()
                .actorUserId(actorId)
                .entityType("INVOICE_ADJUSTMENT")
                .entityId(targetInvoice.getId())
                .action(AuditLog.ACTION_CREATE)
                .oldValues(null)
                .newValues(newValues)
                .createdAt(OffsetDateTime.now(clock.withZone(TimeConfig.ZONE)))
                .build());
    }

    @Transactional
    public void syncUtilityCharges(UtilityCharge utilityCharge, String actorUsername) {
        int year = utilityCharge.getBillingYear();
        int month = utilityCharge.getBillingMonth();
        Long apartmentId = utilityCharge.getApartment().getId();
        invoiceRepository.lockForBillingPeriod(year, month);
        paymentRepository.lockForApartment(apartmentId);

        List<Invoice> invoices = invoiceRepository
                .findByApartment_IdAndBillingYearAndBillingMonthOrderByAdjustmentSequenceAsc(
                        apartmentId, year, month);
        if (invoices.isEmpty()) {
            // The invoice batch has not been generated yet; normal generation will read this charge.
            return;
        }

        Invoice standardInvoice = invoices.stream()
                .filter(invoice -> invoice.getAdjustmentSequence() == null
                        || invoice.getAdjustmentSequence() == 0)
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT, "Không tìm thấy hóa đơn chính của kỳ thu"));

        Map<String, BigDecimal> desiredAmounts = utilityAmounts(utilityCharge);
        Map<String, BigDecimal> alreadyInvoicedAmounts = new LinkedHashMap<>();
        for (String code : desiredAmounts.keySet()) {
            alreadyInvoicedAmounts.put(code, invoices.stream()
                    .flatMap(invoice -> invoice.getLines().stream())
                    .filter(line -> code.equals(line.getFeeType().getCode()))
                    .map(InvoiceLine::getAmount)
                    .filter(java.util.Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(2, RoundingMode.HALF_UP));
        }

        Map<String, BigDecimal> deltas = new LinkedHashMap<>();
        desiredAmounts.forEach((code, desired) -> deltas.put(
                code, desired.subtract(alreadyInvoicedAmounts.getOrDefault(code, BigDecimal.ZERO))
                        .setScale(2, RoundingMode.HALF_UP)));
        if (deltas.values().stream().allMatch(delta -> delta.signum() == 0)) {
            return;
        }

        Invoice targetInvoice = findOpenInvoiceForAdjustment(invoices);
        if (targetInvoice == null) {
            if (deltas.values().stream().anyMatch(delta -> delta.signum() < 0)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Không thể giảm khoản tiện ích đã thu đủ; cần ghi nhận khoản hoàn/điều chỉnh riêng");
            }
            int nextSequence = invoiceRepository.findMaxAdjustmentSequence(apartmentId, year, month) + 1;
            targetInvoice = Invoice.builder()
                    .apartment(standardInvoice.getApartment())
                    .billedToPersonId(standardInvoice.getBilledToPersonId())
                    .billedToNameSnapshot(standardInvoice.getBilledToNameSnapshot())
                    .billingYear(year)
                    .billingMonth(month)
                    .adjustmentSequence(nextSequence)
                    .adjustmentOfInvoiceId(standardInvoice.getId())
                    .createdAt(OffsetDateTime.now(clock.withZone(TimeConfig.ZONE)))
                    .build();
        }

        BigDecimal targetTotalBefore = invoiceTotal(targetInvoice);
        BigDecimal targetPaid = targetInvoice.getId() == null
                ? BigDecimal.ZERO : confirmedPaidAmount(targetInvoice.getId());
        BigDecimal targetTotalAfter = targetTotalBefore.add(
                deltas.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add));
        if (targetTotalAfter.compareTo(targetPaid) < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Không thể giảm hóa đơn xuống thấp hơn số tiền đã thanh toán");
        }

        List<InvoiceLine> newLines = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> entry : deltas.entrySet()) {
            String code = entry.getKey();
            BigDecimal delta = entry.getValue();
            if (delta.signum() == 0) {
                continue;
            }

            InvoiceLine targetLine = targetInvoice.getLines().stream()
                    .filter(line -> code.equals(line.getFeeType().getCode()))
                    .findFirst()
                    .orElse(null);
            BigDecimal currentTargetAmount = targetLine == null
                    ? BigDecimal.ZERO : targetLine.getAmount();
            BigDecimal revisedAmount = currentTargetAmount.add(delta).setScale(2, RoundingMode.HALF_UP);
            if (revisedAmount.signum() < 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Khoản giảm tiện ích vượt quá số tiền chưa thanh toán của kỳ này");
            }

            if (targetLine == null) {
                FeeType feeType = findOrCreateUtilityFeeType(code);
                targetLine = buildDirectAmountLine(
                        feeType, revisedAmount, utilityDescription(code));
                targetInvoice.addLine(targetLine);
                newLines.add(targetLine);
            } else {
                targetLine.setAmount(revisedAmount);
                targetLine.setUnitPriceSnapshot(revisedAmount);
            }
        }

        if (targetInvoice.getId() == null) {
            invoiceRepository.save(targetInvoice);
        } else {
            if (!newLines.isEmpty()) {
                invoiceLineRepository.saveAll(newLines);
            }
            invoiceRepository.save(targetInvoice);
        }

        Long actorId = userRepository.findByUsername(actorUsername).map(User::getId).orElse(null);
        Map<String, Object> oldValues = new LinkedHashMap<>();
        oldValues.put("utilityAmounts", alreadyInvoicedAmounts);
        Map<String, Object> newValues = new LinkedHashMap<>();
        newValues.put("invoiceId", targetInvoice.getId());
        newValues.put("adjustmentSequence", targetInvoice.getAdjustmentSequence());
        newValues.put("utilityAmounts", desiredAmounts);
        newValues.put("providerReference", utilityCharge.getProviderReference());
        auditLogRepository.save(AuditLog.builder()
                .actorUserId(actorId)
                .entityType("INVOICE_UTILITY_SYNC")
                .entityId(targetInvoice.getId())
                .action(AuditLog.ACTION_UPDATE)
                .oldValues(oldValues)
                .newValues(newValues)
                .createdAt(OffsetDateTime.now(clock.withZone(TimeConfig.ZONE)))
                .build());
    }

    private Invoice findOpenInvoiceForAdjustment(List<Invoice> invoices) {
        for (Invoice invoice : invoices) {
            BigDecimal total = invoice.getLines().stream()
                    .map(InvoiceLine::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal paid = confirmedPaidAmount(invoice.getId());
            if (paid.compareTo(total) < 0) {
                return invoice;
            }
        }
        return null;
    }

    private BigDecimal confirmedPaidAmount(Long invoiceId) {
        return paymentAllocationRepository.sumConfirmedPaidByInvoiceIds(List.of(invoiceId))
                .stream()
                .map(PaymentAllocationRepository.AllocationSumProjection::getTotalPaid)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal invoiceTotal(Invoice invoice) {
        return invoice.getLines().stream()
                .map(InvoiceLine::getAmount)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private Map<String, BigDecimal> utilityAmounts(UtilityCharge charge) {
        Map<String, BigDecimal> amounts = new LinkedHashMap<>();
        amounts.put(FeeType.CODE_ELECTRICITY, safeAmount(charge.getElectricityAmount()));
        amounts.put(FeeType.CODE_WATER, safeAmount(charge.getWaterAmount()));
        amounts.put(FeeType.CODE_INTERNET, safeAmount(charge.getInternetAmount()));
        return amounts;
    }

    private BigDecimal safeAmount(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : amount.setScale(2, RoundingMode.HALF_UP);
    }

    private FeeType findOrCreateUtilityFeeType(String code) {
        return findOrCreateFeeType(code, utilityDescription(code));
    }

    private String utilityDescription(String code) {
        return switch (code) {
            case FeeType.CODE_ELECTRICITY -> "Tiền điện theo thông báo nhà cung cấp";
            case FeeType.CODE_WATER -> "Tiền nước theo thông báo nhà cung cấp";
            case FeeType.CODE_INTERNET -> "Tiền internet theo thông báo nhà cung cấp";
            default -> code;
        };
    }

    @Transactional(readOnly = true)
    public PageResponse<InvoiceResponseDTO> getInvoices(Integer year,
                                                        Integer month,
                                                        Long apartmentId,
                                                        InvoiceStatus status,
                                                        boolean outstandingOnly,
                                                        int page,
                                                        int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Invoice> pageResult;
        if (status == null) {
            pageResult = invoiceRepository.findFilteredNoStatus(
                    year, month, apartmentId, outstandingOnly, pageable);
        } else if (status == InvoiceStatus.UNPAID) {
            pageResult = invoiceRepository.findFilteredUnpaid(
                    year, month, apartmentId, outstandingOnly, pageable);
        } else if (status == InvoiceStatus.PARTIAL) {
            pageResult = invoiceRepository.findFilteredPartial(
                    year, month, apartmentId, outstandingOnly, pageable);
        } else {
            pageResult = invoiceRepository.findFilteredPaid(
                    year, month, apartmentId, pageable);
        }
        return toPageResponse(pageResult);
    }

    @Transactional(readOnly = true)
    public InvoiceResponseDTO getInvoiceById(Long id) {
        Invoice invoice = invoiceRepository.findDetailById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hóa đơn với ID: " + id));
        BigDecimal paidAmount = paymentAllocationRepository
                .sumConfirmedPaidByInvoiceIds(List.of(id))
                .stream()
                .map(PaymentAllocationRepository.AllocationSumProjection::getTotalPaid)
                .findFirst()
                .orElse(BigDecimal.ZERO);
        return toResponseDTO(invoice, invoice.getLines(), paidAmount);
    }

    @Transactional(readOnly = true)
    public PageResponse<InvoiceResponseDTO> getMyInvoices(String username,
                                                          Integer year,
                                                          Integer month,
                                                          InvoiceStatus status,
                                                          boolean outstandingOnly,
                                                          int page,
                                                          int size) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Tài khoản không hợp lệ"));
        if (user.getPerson() == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Tài khoản chưa được liên kết với hồ sơ cư dân");
        }

        List<Long> residentApartmentIds = residentRepository
                .findByPerson_IdAndValidToIsNullAndResidenceStatusNot(
                        user.getPerson().getId(), ResidenceStatus.MOVED_OUT)
                .stream()
                .map(residency -> residency.getApartment().getId())
                .toList();

        Pageable pageable = PageRequest.of(page, size);
        Page<Invoice> pageResult = invoiceRepository.findMineForPerson(
                user.getPerson().getId(),
                residentApartmentIds.isEmpty() ? List.of(-1L) : residentApartmentIds,
                year,
                month,
                status != null,
                status == InvoiceStatus.UNPAID,
                status == InvoiceStatus.PARTIAL,
                status == InvoiceStatus.PAID,
                outstandingOnly,
                pageable);
        return toPageResponse(pageResult);
    }

    private FeeRate findActiveRate(List<FeeRate> rates, String code) {
        for (FeeRate rate : rates) {
            FeeType feeType = rate.getFeeType();
            if (feeType != null && code.equals(feeType.getCode()) && feeType.isActive()) {
                return rate;
            }
        }
        return null;
    }

    private FeeType findOrCreateFeeType(String code, String name) {
        return feeTypeRepository.findByCode(code).orElseGet(() ->
                feeTypeRepository.save(FeeType.builder()
                        .code(code)
                        .name(name)
                        .description(name)
                        .active(true)
                        .build()));
    }

    private Invoice buildInvoiceForApartment(Apartment apartment,
                                             ApartmentOwnership ownership,
                                             FeeRate serviceRate,
                                             FeeRate managementRate,
                                             int year,
                                             int month,
                                             OffsetDateTime now) {
        Invoice invoice = Invoice.builder()
                .apartment(apartment)
                .billedToPersonId(ownership.getPerson().getId())
                .billedToNameSnapshot(ownership.getPerson().getFullName())
                .billingYear(year)
                .billingMonth(month)
                .adjustmentSequence(0)
                .createdAt(now)
                .build();

        BigDecimal area = apartment.getAreaM2();
        invoice.addLine(buildLine(area, serviceRate));
        invoice.addLine(buildLine(area, managementRate));
        return invoice;
    }

    private InvoiceLine buildLine(BigDecimal areaSnapshot, FeeRate feeRate) {
        BigDecimal unitPrice = feeRate.getRatePerM2();
        BigDecimal amount = areaSnapshot.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);
        return InvoiceLine.builder()
                .feeType(feeRate.getFeeType())
                .feeRate(feeRate)
                .areaSnapshot(areaSnapshot)
                .quantitySnapshot(areaSnapshot)
                .unitLabelSnapshot("m²")
                .descriptionSnapshot(feeRate.getFeeType().getName())
                .unitPriceSnapshot(unitPrice)
                .amount(amount)
                .build();
    }

    private InvoiceLine buildVehicleLine(RegisteredVehicle vehicle) {
        FeeType feeType = findOrCreateFeeType(
                vehicle.getVehicleType() == VehicleType.CAR
                        ? FeeType.CODE_PARKING_CAR : FeeType.CODE_PARKING_MOTORCYCLE,
                vehicle.getVehicleType() == VehicleType.CAR ? "Phí gửi ô tô" : "Phí gửi xe máy");
        BigDecimal unitPrice = vehicle.getVehicleType() == VehicleType.CAR
                ? CAR_MONTHLY_RATE : MOTORCYCLE_MONTHLY_RATE;
        BigDecimal amount = unitPrice.setScale(2, RoundingMode.HALF_UP);
        return InvoiceLine.builder()
                .feeType(feeType)
                .quantitySnapshot(BigDecimal.ONE)
                .unitLabelSnapshot("xe")
                .descriptionSnapshot(feeType.getName() + " - " + vehicle.getPlateNumber())
                .sourceReferenceSnapshot(vehicleReference(vehicle.getPlateNumber()))
                .unitPriceSnapshot(unitPrice)
                .amount(amount)
                .build();
    }

    private String vehicleReference(String plateNumber) {
        return "VEHICLE:" + plateNumber.trim().toUpperCase();
    }

    private InvoiceLine buildDirectAmountLine(FeeType feeType, BigDecimal amount, String description) {
        BigDecimal normalizedAmount = amount == null
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : amount.setScale(2, RoundingMode.HALF_UP);
        return InvoiceLine.builder()
                .feeType(feeType)
                .quantitySnapshot(BigDecimal.ONE)
                .unitLabelSnapshot("khoản")
                .descriptionSnapshot(description)
                .sourceReferenceSnapshot("UTILITY:" + feeType.getCode())
                .unitPriceSnapshot(normalizedAmount)
                .amount(normalizedAmount)
                .build();
    }

    private PageResponse<InvoiceResponseDTO> toPageResponse(Page<Invoice> pageResult) {
        List<Invoice> invoices = pageResult.getContent();
        if (invoices.isEmpty()) {
            return new PageResponse<>(
                    List.of(),
                    pageResult.getNumber(),
                    pageResult.getSize(),
                    pageResult.getTotalElements(),
                    pageResult.getTotalPages()
            );
        }

        List<Long> invoiceIds = invoices.stream().map(Invoice::getId).toList();
        Map<Long, List<InvoiceLine>> linesByInvoiceId = invoiceLineRepository
                .findByInvoiceIdsWithFeeType(invoiceIds)
                .stream()
                .collect(Collectors.groupingBy(line -> line.getInvoice().getId()));
        Map<Long, BigDecimal> paidByInvoiceId = paymentAllocationRepository
                .sumConfirmedPaidByInvoiceIds(invoiceIds)
                .stream()
                .collect(Collectors.toMap(
                        PaymentAllocationRepository.AllocationSumProjection::getTargetId,
                        PaymentAllocationRepository.AllocationSumProjection::getTotalPaid,
                        BigDecimal::add
                ));

        List<InvoiceResponseDTO> content = invoices.stream()
                .map(inv -> toResponseDTO(
                        inv,
                        linesByInvoiceId.getOrDefault(inv.getId(), List.of()),
                        paidByInvoiceId.getOrDefault(inv.getId(), BigDecimal.ZERO)))
                .toList();

        return new PageResponse<>(
                content,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages()
        );
    }

    private InvoiceResponseDTO toResponseDTO(Invoice invoice, List<InvoiceLine> lines, BigDecimal rawPaidAmount) {
        List<InvoiceLineResponseDTO> lineDTOs = lines.stream()
                .map(line -> InvoiceLineResponseDTO.builder()
                        .id(line.getId())
                        .feeTypeCode(line.getFeeType().getCode())
                        .feeTypeName(line.getDescriptionSnapshot() != null
                                ? line.getDescriptionSnapshot() : line.getFeeType().getName())
                        .feeRateId(line.getFeeRate() != null ? line.getFeeRate().getId() : null)
                        .areaSnapshot(line.getAreaSnapshot())
                        .quantitySnapshot(line.getQuantitySnapshot() != null
                                ? line.getQuantitySnapshot() : line.getAreaSnapshot())
                        .unitLabelSnapshot(line.getUnitLabelSnapshot() != null
                                ? line.getUnitLabelSnapshot() : "m²")
                        .descriptionSnapshot(line.getDescriptionSnapshot())
                        .sourceReferenceSnapshot(line.getSourceReferenceSnapshot())
                        .unitPriceSnapshot(line.getUnitPriceSnapshot())
                        .amount(line.getAmount())
                        .build())
                .toList();

        BigDecimal totalAmount = lineDTOs.stream()
                .map(InvoiceLineResponseDTO::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal paidAmount = (rawPaidAmount != null ? rawPaidAmount : BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal remainingAmount = totalAmount.subtract(paidAmount).max(BigDecimal.ZERO);

        InvoiceStatus status;
        if (paidAmount.compareTo(BigDecimal.ZERO) <= 0) {
            status = InvoiceStatus.UNPAID;
        } else if (paidAmount.compareTo(totalAmount) >= 0) {
            status = InvoiceStatus.PAID;
        } else {
            status = InvoiceStatus.PARTIAL;
        }

        return InvoiceResponseDTO.builder()
                .id(invoice.getId())
                .apartmentId(invoice.getApartment().getId())
                .roomNumber(invoice.getApartment().getRoomNumber())
                .billedToPersonId(invoice.getBilledToPersonId())
                .billedToName(invoice.getBilledToNameSnapshot())
                .adjustmentSequence(invoice.getAdjustmentSequence())
                .adjustmentOfInvoiceId(invoice.getAdjustmentOfInvoiceId())
                .billingYear(invoice.getBillingYear())
                .billingMonth(invoice.getBillingMonth())
                .totalAmount(totalAmount)
                .paidAmount(paidAmount)
                .remainingAmount(remainingAmount)
                .status(status)
                .createdAt(invoice.getCreatedAt())
                .lines(lineDTOs)
                .build();
    }
}

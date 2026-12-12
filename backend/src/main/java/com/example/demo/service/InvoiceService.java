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
import com.example.demo.entity.ResidenceStatus;
import com.example.demo.entity.User;
import com.example.demo.exception.FeeConfigNotFoundException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.AuditLogRepository;
import com.example.demo.repository.FeeRateRepository;
import com.example.demo.repository.InvoiceLineRepository;
import com.example.demo.repository.InvoiceRepository;
import com.example.demo.repository.PaymentAllocationRepository;
import com.example.demo.repository.ResidentRepository;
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
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InvoiceService {

    private static final String ENTITY_TYPE_INVOICE_BATCH = "INVOICE_BATCH";
    private static final List<String> REQUIRED_FEE_CODES = List.of(
            FeeType.CODE_SERVICE_FEE,
            FeeType.CODE_MANAGEMENT_FEE
    );

    private final InvoiceRepository invoiceRepository;
    private final InvoiceLineRepository invoiceLineRepository;
    private final PaymentAllocationRepository paymentAllocationRepository;
    private final ApartmentRepository apartmentRepository;
    private final FeeRateRepository feeRateRepository;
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

        if (invoiceRepository.existsByBillingYearAndBillingMonth(year, month)) {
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

        // Dùng findAll() (không Sort) để không kích hoạt @EntityGraph(residents) gây join thừa
        List<Apartment> validApartments = apartmentRepository.findAll().stream()
                .filter(apt -> apt.getAreaM2() != null && apt.getAreaM2().compareTo(BigDecimal.ZERO) > 0)
                .toList();

        if (validApartments.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Chưa có căn hộ hợp lệ (diện tích > 0) để lập bảng kê");
        }

        OffsetDateTime now = OffsetDateTime.now(hcmClock);
        List<Invoice> invoicesToSave = new ArrayList<>(validApartments.size());
        BigDecimal totalPeriodAmount = BigDecimal.ZERO;

        for (Apartment apartment : validApartments) {
            Invoice invoice = buildInvoiceForApartment(apartment, serviceRate, managementRate, year, month, now);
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

        List<Long> apartmentIds = residentRepository
                .findByPerson_IdAndValidToIsNullAndResidenceStatusNot(
                        user.getPerson().getId(), ResidenceStatus.MOVED_OUT)
                .stream()
                .map(residency -> residency.getApartment().getId())
                .distinct()
                .toList();

        if (apartmentIds.isEmpty()) {
            return new PageResponse<>(List.of(), page, size, 0L, 0);
        }

        Pageable pageable = PageRequest.of(page, size);
        Page<Invoice> pageResult;
        if (status == null) {
            pageResult = invoiceRepository.findMineFilteredNoStatus(
                    apartmentIds, year, month, outstandingOnly, pageable);
        } else if (status == InvoiceStatus.UNPAID) {
            pageResult = invoiceRepository.findMineFilteredUnpaid(
                    apartmentIds, year, month, outstandingOnly, pageable);
        } else if (status == InvoiceStatus.PARTIAL) {
            pageResult = invoiceRepository.findMineFilteredPartial(
                    apartmentIds, year, month, outstandingOnly, pageable);
        } else {
            pageResult = invoiceRepository.findMineFilteredPaid(
                    apartmentIds, year, month, pageable);
        }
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

    private Invoice buildInvoiceForApartment(Apartment apartment,
                                             FeeRate serviceRate,
                                             FeeRate managementRate,
                                             int year,
                                             int month,
                                             OffsetDateTime now) {
        Invoice invoice = Invoice.builder()
                .apartment(apartment)
                .billingYear(year)
                .billingMonth(month)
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
                .unitPriceSnapshot(unitPrice)
                .amount(amount)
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
                        .feeTypeName(line.getFeeType().getName())
                        .feeRateId(line.getFeeRate().getId())
                        .areaSnapshot(line.getAreaSnapshot())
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

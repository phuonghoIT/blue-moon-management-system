package com.example.demo.service;

import com.example.demo.config.TimeConfig;
import com.example.demo.dto.CreatePaymentRequestDTO;
import com.example.demo.dto.InvoiceLineResponseDTO;
import com.example.demo.dto.PageResponse;
import com.example.demo.dto.PayableItemsResponseDTO;
import com.example.demo.dto.PaymentAllocationItemDTO;
import com.example.demo.dto.PaymentAllocationResponseDTO;
import com.example.demo.dto.PaymentResponseDTO;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.AuditLog;
import com.example.demo.entity.Campaign;
import com.example.demo.entity.CampaignStatus;
import com.example.demo.entity.Contribution;
import com.example.demo.entity.ContributionStatus;
import com.example.demo.entity.Invoice;
import com.example.demo.entity.InvoiceLine;
import com.example.demo.entity.InvoiceStatus;
import com.example.demo.entity.Payment;
import com.example.demo.entity.PaymentAllocation;
import com.example.demo.entity.PaymentStatus;
import com.example.demo.entity.ResidenceStatus;
import com.example.demo.entity.Residencies;
import com.example.demo.entity.User;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.ApartmentOwnershipRepository;
import com.example.demo.repository.AuditLogRepository;
import com.example.demo.repository.CampaignRepository;
import com.example.demo.repository.ContributionRepository;
import com.example.demo.repository.InvoiceLineRepository;
import com.example.demo.repository.InvoiceRepository;
import com.example.demo.repository.PaymentAllocationRepository;
import com.example.demo.repository.PaymentRepository;
import com.example.demo.repository.ResidentRepository;
import com.example.demo.repository.UserRepository;
import com.example.demo.util.VietnameseCurrencyUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private static final String ENTITY_TYPE_PAYMENT = "PAYMENT";
    private static final String ACTION_PAYMENT_CONFIRM = "PAYMENT_CONFIRM";
    private static final OffsetDateTime MIN_PAID_AT =
            OffsetDateTime.of(1970, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC);
    private static final OffsetDateTime MAX_PAID_AT_EXCLUSIVE =
            OffsetDateTime.of(2999, 12, 31, 23, 59, 59, 0, ZoneOffset.UTC);

    private final PaymentRepository paymentRepository;
    private final PaymentAllocationRepository paymentAllocationRepository;
    private final ApartmentRepository apartmentRepository;
    private final ApartmentOwnershipRepository apartmentOwnershipRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceLineRepository invoiceLineRepository;
    private final ContributionRepository contributionRepository;
    private final CampaignRepository campaignRepository;
    private final ResidentRepository residentRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final ReceiptPdfService receiptPdfService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PayableItemsResponseDTO getPayableItems(Long apartmentId) {
        Apartment apartment = apartmentRepository.findById(apartmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy căn hộ với ID: " + apartmentId));

        String householdHeadName = resolveHouseholdHeadName(apartmentId);

        List<Invoice> invoices = invoiceRepository.findByApartmentIdOrderByPeriodAsc(apartmentId);
        List<PayableItemsResponseDTO.PayableInvoiceDTO> unpaidInvoices = buildPayableInvoices(invoices);

        List<Contribution> contributions = contributionRepository
                .findByApartment_IdOrderByCreatedAtDesc(apartmentId)
                .stream()
                .filter(c -> c.getStatus() != ContributionStatus.CANCELLED)
                .toList();
        List<PayableItemsResponseDTO.PayableContributionDTO> pendingContributions =
                buildPayableContributions(contributions);

        LocalDate today = LocalDate.now(clock.withZone(TimeConfig.ZONE));
        List<PayableItemsResponseDTO.OpenCampaignDTO> openCampaigns = campaignRepository
                .findByStatusOrderByStartDateDesc(CampaignStatus.OPEN)
                .stream()
                .filter(c -> !today.isBefore(c.getStartDate()) && !today.isAfter(c.getEndDate()))
                .map(c -> PayableItemsResponseDTO.OpenCampaignDTO.builder()
                        .campaignId(c.getId())
                        .name(c.getName())
                        .description(c.getDescription())
                        .suggestedAmount(c.getSuggestedAmount())
                        .startDate(c.getStartDate())
                        .endDate(c.getEndDate())
                        .build())
                .toList();

        return PayableItemsResponseDTO.builder()
                .apartmentId(apartment.getId())
                .roomNumber(apartment.getRoomNumber())
                .householdHeadName(householdHeadName)
                .unpaidInvoices(unpaidInvoices)
                .pendingContributions(pendingContributions)
                .openCampaigns(openCampaigns)
                .build();
    }

    @Transactional
    public PaymentResponseDTO createPayment(CreatePaymentRequestDTO request, String actorUsername) {
        User actorUser = userRepository.findByUsername(actorUsername)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Tài khoản không hợp lệ"));

        Long apartmentId = request.getApartmentId();
        paymentRepository.lockForApartment(apartmentId);

        Apartment apartment = apartmentRepository.findById(apartmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy căn hộ với ID: " + apartmentId));

        validateNoDuplicateTargets(request.getItems());

        Set<Long> invoiceIds = new HashSet<>();
        Set<Long> contributionIds = new HashSet<>();
        Set<Long> campaignIds = new HashSet<>();
        for (PaymentAllocationItemDTO item : request.getItems()) {
            if (item.getInvoiceId() != null) {
                invoiceIds.add(item.getInvoiceId());
            } else if (item.getContributionId() != null) {
                contributionIds.add(item.getContributionId());
            } else if (item.getCampaignId() != null) {
                campaignIds.add(item.getCampaignId());
            }
        }

        Map<Long, Invoice> invoiceMap = invoiceIds.isEmpty() ? Map.of() :
                invoiceRepository.findAllById(invoiceIds).stream()
                        .collect(Collectors.toMap(Invoice::getId, Function.identity()));
        Map<Long, List<InvoiceLine>> invoiceLinesMap = invoiceIds.isEmpty() ? Map.of() :
                invoiceLineRepository.findByInvoiceIdsWithFeeType(invoiceIds).stream()
                        .collect(Collectors.groupingBy(line -> line.getInvoice().getId()));
        Map<Long, BigDecimal> invoicePaidMap = invoiceIds.isEmpty() ? Map.of() :
                toSumMap(paymentAllocationRepository.sumConfirmedPaidByInvoiceIds(invoiceIds));

        Map<Long, Contribution> contributionMap = contributionIds.isEmpty() ? Map.of() :
                contributionRepository.findAllById(contributionIds).stream()
                        .collect(Collectors.toMap(Contribution::getId, Function.identity()));
        Map<Long, BigDecimal> contributionPaidMap = contributionIds.isEmpty() ? Map.of() :
                toSumMap(paymentAllocationRepository.sumConfirmedPaidByContributionIds(contributionIds));

        Map<Long, Campaign> campaignMap = campaignIds.isEmpty() ? Map.of() :
                campaignRepository.findAllById(campaignIds).stream()
                        .collect(Collectors.toMap(Campaign::getId, Function.identity()));

        Clock hcmClock = clock.withZone(TimeConfig.ZONE);
        OffsetDateTime now = OffsetDateTime.now(hcmClock);
        LocalDate today = now.toLocalDate();

        String resolvedPayerName = (request.getPayerName() != null && !request.getPayerName().isBlank())
                ? request.getPayerName().trim()
                : resolveDefaultPayerName(apartment);

        Payment payment = Payment.builder()
                .apartment(apartment)
                .paymentMethod(request.getPaymentMethod())
                .paidAt(now)
                .receivedBy(actorUser)
                .payerName(resolvedPayerName)
                .note(request.getNote() != null ? request.getNote().trim() : null)
                .status(PaymentStatus.CONFIRMED)
                .build();

        BigDecimal totalAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        List<Map<String, Object>> oldItemSnapshots = new ArrayList<>();
        List<Map<String, Object>> newItemSnapshots = new ArrayList<>();

        for (PaymentAllocationItemDTO item : request.getItems()) {
            BigDecimal itemAmount = item.getAmount().setScale(2, RoundingMode.HALF_UP);
            totalAmount = totalAmount.add(itemAmount);

            if (item.getInvoiceId() != null) {
                Invoice invoice = invoiceMap.get(item.getInvoiceId());
                if (invoice == null) {
                    throw new ResourceNotFoundException("Không tìm thấy hóa đơn với ID: " + item.getInvoiceId());
                }
                if (!invoice.getApartment().getId().equals(apartmentId)) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Hóa đơn #" + invoice.getId() + " không thuộc căn hộ đang thu phí");
                }

                BigDecimal invoiceTotal = invoiceLinesMap.getOrDefault(invoice.getId(), List.of()).stream()
                        .map(InvoiceLine::getAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                        .setScale(2, RoundingMode.HALF_UP);
                BigDecimal paidBefore = invoicePaidMap.getOrDefault(invoice.getId(), BigDecimal.ZERO)
                        .setScale(2, RoundingMode.HALF_UP);
                BigDecimal remainingBefore = invoiceTotal.subtract(paidBefore).max(BigDecimal.ZERO);

                if (itemAmount.compareTo(remainingBefore) > 0) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            String.format("Số tiền thu vượt quá công nợ còn lại của hóa đơn tháng %02d/%d (còn nợ: %s)",
                                    invoice.getBillingMonth(), invoice.getBillingYear(), remainingBefore));
                }

                BigDecimal paidAfter = paidBefore.add(itemAmount);
                BigDecimal remainingAfter = invoiceTotal.subtract(paidAfter).max(BigDecimal.ZERO);

                oldItemSnapshots.add(buildInvoiceAuditSnapshot(invoice, paidBefore, remainingBefore,
                        deriveInvoiceStatus(paidBefore, invoiceTotal)));
                newItemSnapshots.add(buildInvoiceAuditSnapshot(invoice, paidAfter, remainingAfter,
                        deriveInvoiceStatus(paidAfter, invoiceTotal)));

                payment.addAllocation(PaymentAllocation.builder()
                        .invoice(invoice)
                        .amount(itemAmount)
                        .build());

            } else if (item.getContributionId() != null) {
                Contribution contribution = contributionMap.get(item.getContributionId());
                if (contribution == null) {
                    throw new ResourceNotFoundException(
                            "Không tìm thấy khoản đóng góp với ID: " + item.getContributionId());
                }
                if (!contribution.getApartment().getId().equals(apartmentId)) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Khoản đóng góp #" + contribution.getId() + " không thuộc căn hộ đang thu phí");
                }
                if (contribution.getStatus() == ContributionStatus.CANCELLED) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Khoản đóng góp #" + contribution.getId() + " đã bị hủy");
                }

                BigDecimal pledged = contribution.getAmount().setScale(2, RoundingMode.HALF_UP);
                BigDecimal paidBefore = contributionPaidMap.getOrDefault(contribution.getId(), BigDecimal.ZERO)
                        .setScale(2, RoundingMode.HALF_UP);
                BigDecimal remainingBefore = pledged.subtract(paidBefore).max(BigDecimal.ZERO);

                if (itemAmount.compareTo(remainingBefore) > 0) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Số tiền thu vượt quá số tiền còn lại của khoản đóng góp #" + contribution.getId());
                }

                ContributionStatus oldStatus = contribution.getStatus();
                BigDecimal paidAfter = paidBefore.add(itemAmount);
                ContributionStatus newStatus = paidAfter.compareTo(pledged) >= 0
                        ? ContributionStatus.PAID
                        : ContributionStatus.PARTIAL;
                contribution.setStatus(newStatus);
                contributionRepository.save(contribution);

                oldItemSnapshots.add(buildContributionAuditSnapshot(contribution, paidBefore,
                        remainingBefore, oldStatus));
                newItemSnapshots.add(buildContributionAuditSnapshot(contribution, paidAfter,
                        pledged.subtract(paidAfter).max(BigDecimal.ZERO), newStatus));

                payment.addAllocation(PaymentAllocation.builder()
                        .contribution(contribution)
                        .amount(itemAmount)
                        .build());

            } else {
                Campaign campaign = campaignMap.get(item.getCampaignId());
                if (campaign == null) {
                    throw new ResourceNotFoundException(
                            "Không tìm thấy đợt vận động với ID: " + item.getCampaignId());
                }
                if (campaign.getStatus() != CampaignStatus.OPEN
                        || today.isBefore(campaign.getStartDate())
                        || today.isAfter(campaign.getEndDate())) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Đợt vận động '" + campaign.getName() + "' hiện không nhận đóng góp");
                }

                Contribution newContribution = Contribution.builder()
                        .campaign(campaign)
                        .apartment(apartment)
                        .amount(itemAmount)
                        .status(ContributionStatus.PAID)
                        .build();
                Contribution savedContribution = contributionRepository.save(newContribution);

                oldItemSnapshots.add(Map.of(
                        "type", "WALK_IN_CONTRIBUTION",
                        "campaignId", campaign.getId(),
                        "status", "NONE"));
                newItemSnapshots.add(buildContributionAuditSnapshot(
                        savedContribution, itemAmount, BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                        ContributionStatus.PAID));

                payment.addAllocation(PaymentAllocation.builder()
                        .contribution(savedContribution)
                        .amount(itemAmount)
                        .build());
            }
        }

        paymentRepository.ensureReceiptSequenceExists();
        Long seq = paymentRepository.nextReceiptSequence();
        String receiptNumber = String.format("PT-%04d%02d-%06d", now.getYear(), now.getMonthValue(), seq);

        payment.setReceiptNumber(receiptNumber);
        payment.setTotalAmount(totalAmount);
        Payment savedPayment = paymentRepository.save(payment);

        Map<String, Object> oldValues = new LinkedHashMap<>();
        oldValues.put("items", oldItemSnapshots);

        Map<String, Object> newValues = new LinkedHashMap<>();
        newValues.put("receiptNumber", savedPayment.getReceiptNumber());
        newValues.put("apartmentId", apartmentId);
        newValues.put("paymentMethod", savedPayment.getPaymentMethod().name());
        newValues.put("totalAmount", totalAmount);
        newValues.put("actorUsername", actorUsername);
        newValues.put("items", newItemSnapshots);

        AuditLog auditLog = AuditLog.builder()
                .actorUserId(actorUser.getId())
                .entityType(ENTITY_TYPE_PAYMENT)
                .entityId(savedPayment.getId())
                .action(ACTION_PAYMENT_CONFIRM)
                .oldValues(oldValues)
                .newValues(newValues)
                .createdAt(now)
                .build();
        auditLogRepository.save(auditLog);

        Payment detailed = paymentRepository.findDetailById(savedPayment.getId()).orElse(savedPayment);
        return toResponseDTO(detailed);
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentResponseDTO> getPayments(Long apartmentId,
                                                        LocalDate fromDate,
                                                        LocalDate toDate,
                                                        int page,
                                                        int size) {
        validateDateRange(fromDate, toDate);
        OffsetDateTime fromBound = toFromBound(fromDate);
        OffsetDateTime toExclusiveBound = toExclusiveBound(toDate);

        Page<Payment> pageResult = paymentRepository.findFiltered(
                apartmentId, fromBound, toExclusiveBound, PageRequest.of(page, size));
        return toPageResponse(pageResult);
    }

    @Transactional(readOnly = true)
    public PaymentResponseDTO getPaymentById(Long id) {
        Payment payment = paymentRepository.findDetailById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy biên lai với ID: " + id));
        return toResponseDTO(payment);
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentResponseDTO> getMyPayments(String username,
                                                          LocalDate fromDate,
                                                          LocalDate toDate,
                                                          int page,
                                                          int size) {
        validateDateRange(fromDate, toDate);
        User user = resolveResidentUser(username);
        List<Long> apartmentIds = resolveResidentApartmentIds(user);

        OffsetDateTime fromBound = toFromBound(fromDate);
        OffsetDateTime toExclusiveBound = toExclusiveBound(toDate);
        Page<Payment> pageResult = paymentRepository.findMineForPersonFiltered(
                user.getPerson().getId(),
                apartmentIds.isEmpty() ? List.of(-1L) : apartmentIds,
                fromBound,
                toExclusiveBound,
                PageRequest.of(page, size));
        return toPageResponse(pageResult);
    }

    @Transactional(readOnly = true)
    public PaymentResponseDTO getMyPaymentById(String username, Long id) {
        User user = resolveResidentUser(username);
        List<Long> apartmentIds = resolveResidentApartmentIds(user);
        Payment payment = paymentRepository.findDetailById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy biên lai với ID: " + id));
        boolean residentOfApartment = apartmentIds.contains(payment.getApartment().getId());
        boolean billedOwner = payment.getAllocations().stream()
                .map(PaymentAllocation::getInvoice)
                .filter(java.util.Objects::nonNull)
                .anyMatch(invoice -> user.getPerson().getId().equals(invoice.getBilledToPersonId()));
        if (!residentOfApartment && !billedOwner) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Bạn không có quyền xem biên lai của căn hộ khác");
        }
        return toResponseDTO(payment);
    }

    @Transactional(readOnly = true)
    public byte[] exportReceiptPdf(Long id) {
        PaymentResponseDTO receipt = getPaymentById(id);
        return receiptPdfService.generateReceiptPdf(receipt);
    }

    @Transactional(readOnly = true)
    public byte[] exportMyReceiptPdf(String username, Long id) {
        PaymentResponseDTO receipt = getMyPaymentById(username, id);
        return receiptPdfService.generateReceiptPdf(receipt);
    }

    private void validateNoDuplicateTargets(List<PaymentAllocationItemDTO> items) {
        Set<Long> seenInvoices = new HashSet<>();
        Set<Long> seenContributions = new HashSet<>();
        Set<Long> seenCampaigns = new HashSet<>();

        for (PaymentAllocationItemDTO item : items) {
            if (item.getInvoiceId() != null && !seenInvoices.add(item.getInvoiceId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Trùng lặp invoiceId trong danh sách thanh toán: " + item.getInvoiceId());
            }
            if (item.getContributionId() != null && !seenContributions.add(item.getContributionId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Trùng lặp contributionId trong danh sách thanh toán: " + item.getContributionId());
            }
            if (item.getCampaignId() != null && !seenCampaigns.add(item.getCampaignId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Trùng lặp campaignId trong danh sách thanh toán: " + item.getCampaignId());
            }
        }
    }

    private List<PayableItemsResponseDTO.PayableInvoiceDTO> buildPayableInvoices(List<Invoice> invoices) {
        if (invoices.isEmpty()) {
            return List.of();
        }
        List<Long> invoiceIds = invoices.stream().map(Invoice::getId).toList();
        Map<Long, List<InvoiceLine>> linesByInvoiceId = invoiceLineRepository
                .findByInvoiceIdsWithFeeType(invoiceIds)
                .stream()
                .collect(Collectors.groupingBy(line -> line.getInvoice().getId()));
        Map<Long, BigDecimal> paidByInvoiceId = toSumMap(
                paymentAllocationRepository.sumConfirmedPaidByInvoiceIds(invoiceIds));

        List<PayableItemsResponseDTO.PayableInvoiceDTO> result = new ArrayList<>();
        for (Invoice invoice : invoices) {
            List<InvoiceLine> lines = linesByInvoiceId.getOrDefault(invoice.getId(), List.of());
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
            BigDecimal paidAmount = paidByInvoiceId.getOrDefault(invoice.getId(), BigDecimal.ZERO)
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal remainingAmount = totalAmount.subtract(paidAmount).max(BigDecimal.ZERO);

            if (remainingAmount.compareTo(BigDecimal.ZERO) > 0) {
                result.add(PayableItemsResponseDTO.PayableInvoiceDTO.builder()
                        .invoiceId(invoice.getId())
                        .billingYear(invoice.getBillingYear())
                        .billingMonth(invoice.getBillingMonth())
                        .adjustmentSequence(invoice.getAdjustmentSequence())
                        .totalAmount(totalAmount)
                        .paidAmount(paidAmount)
                        .remainingAmount(remainingAmount)
                        .status(deriveInvoiceStatus(paidAmount, totalAmount))
                        .lines(lineDTOs)
                        .build());
            }
        }
        return result;
    }

    private List<PayableItemsResponseDTO.PayableContributionDTO> buildPayableContributions(
            List<Contribution> contributions) {
        if (contributions.isEmpty()) {
            return List.of();
        }
        List<Long> contributionIds = contributions.stream().map(Contribution::getId).toList();
        Map<Long, BigDecimal> paidByContributionId = toSumMap(
                paymentAllocationRepository.sumConfirmedPaidByContributionIds(contributionIds));

        List<PayableItemsResponseDTO.PayableContributionDTO> result = new ArrayList<>();
        for (Contribution contribution : contributions) {
            BigDecimal pledged = contribution.getAmount().setScale(2, RoundingMode.HALF_UP);
            BigDecimal paidAmount = paidByContributionId.getOrDefault(contribution.getId(), BigDecimal.ZERO)
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal remainingAmount = pledged.subtract(paidAmount).max(BigDecimal.ZERO);

            if (remainingAmount.compareTo(BigDecimal.ZERO) > 0) {
                result.add(PayableItemsResponseDTO.PayableContributionDTO.builder()
                        .contributionId(contribution.getId())
                        .campaignId(contribution.getCampaign().getId())
                        .campaignName(contribution.getCampaign().getName())
                        .pledgedAmount(pledged)
                        .paidAmount(paidAmount)
                        .remainingAmount(remainingAmount)
                        .status(contribution.getStatus())
                        .build());
            }
        }
        return result;
    }

    private User resolveResidentUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Tài khoản không hợp lệ"));
        if (user.getPerson() == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Tài khoản chưa được liên kết với hồ sơ cư dân");
        }
        return user;
    }

    private List<Long> resolveResidentApartmentIds(User user) {
        List<Long> residentApartmentIds = residentRepository
                .findByPerson_IdAndValidToIsNullAndResidenceStatusNot(
                        user.getPerson().getId(), ResidenceStatus.MOVED_OUT)
                .stream()
                .map(residency -> residency.getApartment().getId())
                .toList();
        LocalDate today = LocalDate.now(clock.withZone(TimeConfig.ZONE));
        List<Long> ownedApartmentIds = apartmentOwnershipRepository
                .findOwnedByPersonOn(user.getPerson().getId(), today)
                .stream()
                .map(ownership -> ownership.getApartment().getId())
                .toList();
        return java.util.stream.Stream.concat(
                        residentApartmentIds.stream(), ownedApartmentIds.stream())
                .distinct()
                .toList();
    }

    private String resolveHouseholdHeadName(Long apartmentId) {
        LocalDate today = LocalDate.now(clock.withZone(TimeConfig.ZONE));
        String ownerName = apartmentOwnershipRepository.findByApartment_IdAndValidToIsNull(apartmentId)
                .filter(ownership -> !ownership.getValidFrom().isAfter(today))
                .map(ownership -> ownership.getPerson().getFullName())
                .orElse(null);
        if (ownerName != null) {
            return ownerName;
        }
        List<Residencies> activeResidencies = residentRepository
                .findByApartment_IdAndValidToIsNullAndResidenceStatusNot(apartmentId, ResidenceStatus.MOVED_OUT);
        return activeResidencies.stream()
                .filter(r -> Boolean.TRUE.equals(r.getIsHouseholdHead()))
                .map(r -> r.getPerson().getFullName())
                .findFirst()
                .orElseGet(() -> activeResidencies.stream()
                        .map(r -> r.getPerson().getFullName())
                        .findFirst()
                        .orElse(null));
    }

    private String resolveDefaultPayerName(Apartment apartment) {
        String headName = resolveHouseholdHeadName(apartment.getId());
        if (headName != null && !headName.isBlank()) {
            return headName;
        }
        return "Chủ sở hữu căn hộ " + apartment.getRoomNumber();
    }

    private Map<Long, BigDecimal> toSumMap(Collection<PaymentAllocationRepository.AllocationSumProjection> rows) {
        Map<Long, BigDecimal> map = new HashMap<>();
        for (PaymentAllocationRepository.AllocationSumProjection row : rows) {
            map.put(row.getTargetId(), row.getTotalPaid());
        }
        return map;
    }

    private InvoiceStatus deriveInvoiceStatus(BigDecimal paidAmount, BigDecimal totalAmount) {
        if (paidAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return InvoiceStatus.UNPAID;
        }
        if (paidAmount.compareTo(totalAmount) >= 0) {
            return InvoiceStatus.PAID;
        }
        return InvoiceStatus.PARTIAL;
    }

    private Map<String, Object> buildInvoiceAuditSnapshot(Invoice invoice,
                                                          BigDecimal paidAmount,
                                                          BigDecimal remainingAmount,
                                                          InvoiceStatus status) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("type", "INVOICE");
        snapshot.put("invoiceId", invoice.getId());
        snapshot.put("billingYear", invoice.getBillingYear());
        snapshot.put("billingMonth", invoice.getBillingMonth());
        snapshot.put("paidAmount", paidAmount);
        snapshot.put("remainingAmount", remainingAmount);
        snapshot.put("status", status.name());
        return snapshot;
    }

    private Map<String, Object> buildContributionAuditSnapshot(Contribution contribution,
                                                               BigDecimal paidAmount,
                                                               BigDecimal remainingAmount,
                                                               ContributionStatus status) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("type", "CONTRIBUTION");
        snapshot.put("contributionId", contribution.getId());
        snapshot.put("campaignId", contribution.getCampaign().getId());
        snapshot.put("paidAmount", paidAmount);
        snapshot.put("remainingAmount", remainingAmount);
        snapshot.put("status", status.name());
        return snapshot;
    }

    private void validateDateRange(LocalDate fromDate, LocalDate toDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Ngày bắt đầu không được lớn hơn ngày kết thúc");
        }
    }

    private OffsetDateTime toFromBound(LocalDate fromDate) {
        return fromDate != null
                ? fromDate.atStartOfDay(TimeConfig.ZONE).toOffsetDateTime()
                : MIN_PAID_AT;
    }

    private OffsetDateTime toExclusiveBound(LocalDate toDate) {
        return toDate != null
                ? toDate.plusDays(1).atStartOfDay(TimeConfig.ZONE).toOffsetDateTime()
                : MAX_PAID_AT_EXCLUSIVE;
    }

    private PageResponse<PaymentResponseDTO> toPageResponse(Page<Payment> pageResult) {
        List<PaymentResponseDTO> content = pageResult.getContent().stream()
                .map(this::toSummaryResponseDTO)
                .toList();
        return new PageResponse<>(
                content,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages()
        );
    }

    private PaymentResponseDTO toSummaryResponseDTO(Payment payment) {
        return buildBaseResponse(payment)
                .allocations(List.of())
                .build();
    }

    private PaymentResponseDTO toResponseDTO(Payment payment) {
        List<PaymentAllocationResponseDTO> allocationDTOs = payment.getAllocations().stream()
                .map(allocation -> {
                    if (allocation.getInvoice() != null) {
                        Invoice inv = allocation.getInvoice();
                        return PaymentAllocationResponseDTO.builder()
                                .id(allocation.getId())
                                .itemType("INVOICE")
                        .invoiceId(inv.getId())
                        .billingYear(inv.getBillingYear())
                        .billingMonth(inv.getBillingMonth())
                        .adjustmentSequence(inv.getAdjustmentSequence())
                        .amount(allocation.getAmount())
                                .invoiceLines(inv.getLines().stream()
                                        .map(this::toInvoiceLineResponse)
                                        .toList())
                                .build();
                    }
                    Contribution contrib = allocation.getContribution();
                    return PaymentAllocationResponseDTO.builder()
                            .id(allocation.getId())
                            .itemType("CONTRIBUTION")
                            .contributionId(contrib.getId())
                            .campaignId(contrib.getCampaign().getId())
                            .campaignName(contrib.getCampaign().getName())
                            .amount(allocation.getAmount())
                            .build();
                })
                .toList();

        return buildBaseResponse(payment)
                .allocations(allocationDTOs)
                .build();
    }

    private InvoiceLineResponseDTO toInvoiceLineResponse(InvoiceLine line) {
        return InvoiceLineResponseDTO.builder()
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
                .build();
    }

    private PaymentResponseDTO.PaymentResponseDTOBuilder buildBaseResponse(Payment payment) {
        User receiver = payment.getReceivedBy();
        String receivedByName = (receiver.getPerson() != null && receiver.getPerson().getFullName() != null)
                ? receiver.getPerson().getFullName()
                : receiver.getUsername();

        BigDecimal total = payment.getTotalAmount() != null
                ? payment.getTotalAmount().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        return PaymentResponseDTO.builder()
                .id(payment.getId())
                .receiptNumber(payment.getReceiptNumber())
                .apartmentId(payment.getApartment().getId())
                .roomNumber(payment.getApartment().getRoomNumber())
                .payerName(payment.getPayerName())
                .paymentMethod(payment.getPaymentMethod())
                .totalAmount(total)
                .totalAmountInWords(VietnameseCurrencyUtil.toWords(total))
                .paidAt(payment.getPaidAt())
                .receivedByUserId(receiver.getId())
                .receivedByName(receivedByName)
                .note(payment.getNote())
                .status(payment.getStatus());
    }
}

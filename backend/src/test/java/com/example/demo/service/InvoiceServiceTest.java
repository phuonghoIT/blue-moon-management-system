package com.example.demo.service;

import com.example.demo.dto.GenerateInvoicesRequestDTO;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.FeeRate;
import com.example.demo.entity.FeeType;
import com.example.demo.entity.Invoice;
import com.example.demo.entity.InvoiceLine;
import com.example.demo.entity.InvoiceStatus;
import com.example.demo.entity.ApartmentOwnership;
import com.example.demo.entity.People;
import com.example.demo.entity.RegisteredVehicle;
import com.example.demo.entity.UtilityCharge;
import com.example.demo.entity.User;
import com.example.demo.entity.UserRole;
import com.example.demo.entity.VehicleType;
import com.example.demo.repository.ApartmentOwnershipRepository;
import com.example.demo.repository.ApartmentRepository;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceTest {

    @Mock
    private InvoiceRepository invoiceRepository;
    @Mock
    private InvoiceLineRepository invoiceLineRepository;
    @Mock
    private PaymentAllocationRepository paymentAllocationRepository;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private ApartmentRepository apartmentRepository;
    @Mock
    private ApartmentOwnershipRepository apartmentOwnershipRepository;
    @Mock
    private FeeRateRepository feeRateRepository;
    @Mock
    private FeeTypeRepository feeTypeRepository;
    @Mock
    private RegisteredVehicleRepository registeredVehicleRepository;
    @Mock
    private UtilityChargeRepository utilityChargeRepository;
    @Mock
    private ResidentRepository residentRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuditLogRepository auditLogRepository;
    @Mock
    private java.time.Clock clock;

    @InjectMocks
    private InvoiceService invoiceService;

    @Test
    void forwardsStatusAndOutstandingFilterToPagedQuery() {
        var pageable = PageRequest.of(0, 25);
        when(invoiceRepository.findFilteredPartial(2026, 12, 42L, true, pageable))
                .thenReturn(Page.empty(pageable));

        invoiceService.getInvoices(2026, 12, 42L, InvoiceStatus.PARTIAL, true, 0, 25);

        verify(invoiceRepository).findFilteredPartial(2026, 12, 42L, true, pageable);
    }

    @Test
    void generatesInvoicesOnlyForApartmentsWithAnOwnerDuringBillingPeriod() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-10T00:00:00Z"), ZoneOffset.UTC);
        when(clock.withZone(any(ZoneId.class))).thenReturn(fixedClock);
        when(userRepository.findByUsername("manager")).thenReturn(Optional.of(
                User.builder().id(1L).username("manager").role(UserRole.MANAGER).build()));
        when(invoiceRepository.existsByBillingYearAndBillingMonthAndAdjustmentSequence(2026, 12, 0))
                .thenReturn(false);

        FeeType serviceType = FeeType.builder().code(FeeType.CODE_SERVICE_FEE).active(true).build();
        FeeType managementType = FeeType.builder().code(FeeType.CODE_MANAGEMENT_FEE).active(true).build();
        FeeRate serviceRate = FeeRate.builder()
                .feeType(serviceType)
                .ratePerM2(new BigDecimal("2500.00"))
                .effectiveFrom(LocalDate.of(2026, 1, 1))
                .build();
        FeeRate managementRate = FeeRate.builder()
                .feeType(managementType)
                .ratePerM2(new BigDecimal("7000.00"))
                .effectiveFrom(LocalDate.of(2026, 1, 1))
                .build();
        when(feeRateRepository.findEffectiveRatesOn(anyCollection(), eq(LocalDate.of(2026, 12, 1))))
                .thenReturn(List.of(serviceRate, managementRate));

        Apartment ownedApartment = Apartment.builder()
                .id(10L)
                .roomNumber("A101")
                .areaM2(new BigDecimal("50.00"))
                .build();
        ApartmentOwnership ownership = ApartmentOwnership.builder()
                .apartment(ownedApartment)
                .person(People.builder().id(20L).fullName("Chủ sở hữu").build())
                .validFrom(LocalDate.of(2026, 1, 1))
                .build();
        when(apartmentOwnershipRepository.findBillableOwnersAt(LocalDate.of(2026, 12, 1)))
                .thenReturn(List.of(ownership));
        when(registeredVehicleRepository.findOverlappingPeriod(
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)))
                .thenReturn(List.of(
                        RegisteredVehicle.builder()
                                .apartment(ownedApartment)
                                .vehicleType(VehicleType.MOTORCYCLE)
                                .plateNumber("29A-11111")
                                .build(),
                        RegisteredVehicle.builder()
                                .apartment(ownedApartment)
                                .vehicleType(VehicleType.CAR)
                                .plateNumber("30A-22222")
                                .build()));
        when(utilityChargeRepository.findByBillingYearAndBillingMonthOrderByApartment_RoomNumberAsc(2026, 12))
                .thenReturn(List.of(UtilityCharge.builder()
                        .apartment(ownedApartment)
                        .billingYear(2026)
                        .billingMonth(12)
                        .electricityAmount(new BigDecimal("100.00"))
                        .waterAmount(new BigDecimal("200.00"))
                        .internetAmount(new BigDecimal("300.00"))
                        .build()));
        when(feeTypeRepository.findByCode(anyString())).thenReturn(Optional.empty());
        when(feeTypeRepository.save(any(FeeType.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        List<Invoice> savedInvoices = new ArrayList<>();
        when(invoiceRepository.saveAll(anyList())).thenAnswer(invocation -> {
            List<Invoice> invoices = invocation.getArgument(0);
            savedInvoices.addAll(invoices);
            return invoices;
        });

        var response = invoiceService.generateInvoices(
                GenerateInvoicesRequestDTO.builder().billingYear(2026).billingMonth(12).build(),
                "manager");

        assertEquals(1, response.getTotalInvoicesCreated());
        assertEquals(new BigDecimal("1745600.00"), response.getTotalAmount());
        assertEquals(20L, savedInvoices.get(0).getBilledToPersonId());
        assertEquals(7, savedInvoices.get(0).getLines().size());
        assertEquals(new BigDecimal("70000.00"), savedInvoices.get(0).getLines().get(2).getAmount());
        assertEquals(new BigDecimal("1200000.00"), savedInvoices.get(0).getLines().get(3).getAmount());
        assertEquals(new BigDecimal("100.00"), savedInvoices.get(0).getLines().get(4).getAmount());
        assertEquals(new BigDecimal("200.00"), savedInvoices.get(0).getLines().get(5).getAmount());
        assertEquals(new BigDecimal("300.00"), savedInvoices.get(0).getLines().get(6).getAmount());
        verify(apartmentOwnershipRepository).findBillableOwnersAt(LocalDate.of(2026, 12, 1));
        verify(invoiceRepository, times(1)).saveAll(anyList());
    }

    @Test
    void registrationAfterPaidInvoiceCreatesSamePeriodAdjustmentInvoice() {
        Clock fixedClock = Clock.fixed(Instant.parse("2027-01-10T00:00:00Z"), ZoneOffset.UTC);
        when(clock.withZone(any(ZoneId.class))).thenReturn(fixedClock);
        when(userRepository.findByUsername("manager")).thenReturn(Optional.of(
                User.builder().id(1L).username("manager").role(UserRole.MANAGER).build()));

        Apartment apartment = Apartment.builder()
                .id(42L)
                .roomNumber("V2-A101")
                .areaM2(new BigDecimal("50.00"))
                .build();
        Invoice standardInvoice = Invoice.builder()
                .id(100L)
                .apartment(apartment)
                .billedToPersonId(20L)
                .billedToNameSnapshot("Chủ sở hữu")
                .billingYear(2027)
                .billingMonth(1)
                .adjustmentSequence(0)
                .build();
        standardInvoice.addLine(InvoiceLine.builder()
                .amount(new BigDecimal("100000.00"))
                .build());
        when(invoiceRepository
                .findByApartment_IdAndBillingYearAndBillingMonthAndAdjustmentSequence(42L, 2027, 1, 0))
                .thenReturn(Optional.of(standardInvoice));
        when(invoiceRepository
                .findByApartment_IdAndBillingYearAndBillingMonthAndAdjustmentSequenceGreaterThanOrderByAdjustmentSequenceDesc(
                        42L, 2027, 1, 0))
                .thenReturn(List.of());
        when(paymentAllocationRepository.sumConfirmedPaidByInvoiceIds(List.of(100L)))
                .thenReturn(List.of(new PaymentAllocationRepository.AllocationSumProjection() {
                    @Override
                    public Long getTargetId() {
                        return 100L;
                    }

                    @Override
                    public BigDecimal getTotalPaid() {
                        return new BigDecimal("100000.00");
                    }
                }));
        when(invoiceRepository.findMaxAdjustmentSequence(42L, 2027, 1)).thenReturn(0);

        FeeType carFeeType = FeeType.builder().code(FeeType.CODE_PARKING_CAR)
                .name("Phí gửi ô tô").active(true).build();
        when(feeTypeRepository.findByCode(FeeType.CODE_PARKING_CAR)).thenReturn(Optional.of(carFeeType));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> {
            Invoice adjustment = invocation.getArgument(0);
            adjustment.setId(101L);
            return adjustment;
        });

        RegisteredVehicle vehicle = RegisteredVehicle.builder()
                .id(501L)
                .apartment(apartment)
                .vehicleType(VehicleType.CAR)
                .plateNumber("30A-12345")
                .validFrom(LocalDate.of(2027, 1, 2))
                .build();

        invoiceService.addVehicleRegistrationCharge(vehicle, "manager");

        ArgumentCaptor<Invoice> adjustmentCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(invoiceRepository).save(adjustmentCaptor.capture());
        Invoice adjustment = adjustmentCaptor.getValue();
        assertEquals(1, adjustment.getAdjustmentSequence());
        assertEquals(100L, adjustment.getAdjustmentOfInvoiceId());
        assertEquals(new BigDecimal("1200000.00"), adjustment.getLines().get(0).getAmount());
        assertEquals("VEHICLE:30A-12345",
                adjustment.getLines().get(0).getSourceReferenceSnapshot());
    }

    @Test
    void utilityChargesEnteredAfterPaidInvoiceCreateSamePeriodAdjustment() {
        when(clock.withZone(any(ZoneId.class))).thenReturn(
                Clock.fixed(Instant.parse("2027-01-20T00:00:00Z"), ZoneOffset.UTC));
        when(userRepository.findByUsername("manager")).thenReturn(Optional.of(
                User.builder().id(1L).username("manager").role(UserRole.MANAGER).build()));

        Apartment apartment = Apartment.builder().id(77L).roomNumber("V2-U1").areaM2(new BigDecimal("40.00")).build();
        Invoice standardInvoice = Invoice.builder()
                .id(700L)
                .apartment(apartment)
                .billedToPersonId(70L)
                .billedToNameSnapshot("Utility owner")
                .billingYear(2027)
                .billingMonth(1)
                .adjustmentSequence(0)
                .build();
        FeeType baseType = FeeType.builder().code(FeeType.CODE_SERVICE_FEE).name("Phí dịch vụ").build();
        standardInvoice.addLine(InvoiceLine.builder()
                .feeType(baseType)
                .amount(new BigDecimal("1000.00"))
                .unitPriceSnapshot(new BigDecimal("1000.00"))
                .build());
        for (String code : List.of(
                FeeType.CODE_ELECTRICITY, FeeType.CODE_WATER, FeeType.CODE_INTERNET)) {
            standardInvoice.addLine(InvoiceLine.builder()
                    .feeType(FeeType.builder().code(code).name(code).build())
                    .descriptionSnapshot(code)
                    .sourceReferenceSnapshot("UTILITY:" + code)
                    .quantitySnapshot(BigDecimal.ONE)
                    .unitLabelSnapshot("khoản")
                    .unitPriceSnapshot(BigDecimal.ZERO)
                    .amount(BigDecimal.ZERO)
                    .build());
        }

        when(invoiceRepository.findByApartment_IdAndBillingYearAndBillingMonthOrderByAdjustmentSequenceAsc(
                77L, 2027, 1)).thenReturn(List.of(standardInvoice));
        when(paymentAllocationRepository.sumConfirmedPaidByInvoiceIds(List.of(700L)))
                .thenReturn(List.of(new PaymentAllocationRepository.AllocationSumProjection() {
                    @Override
                    public Long getTargetId() {
                        return 700L;
                    }

                    @Override
                    public BigDecimal getTotalPaid() {
                        return new BigDecimal("1000.00");
                    }
                }));
        when(invoiceRepository.findMaxAdjustmentSequence(77L, 2027, 1)).thenReturn(0);
        when(feeTypeRepository.findByCode(anyString())).thenAnswer(invocation -> {
            String code = invocation.getArgument(0);
            return Optional.of(FeeType.builder().code(code).name(code).build());
        });
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> {
            Invoice adjustment = invocation.getArgument(0);
            adjustment.setId(701L);
            return adjustment;
        });

        UtilityCharge charge = UtilityCharge.builder()
                .apartment(apartment)
                .billingYear(2027)
                .billingMonth(1)
                .electricityAmount(new BigDecimal("500.00"))
                .waterAmount(new BigDecimal("200.00"))
                .internetAmount(new BigDecimal("300.00"))
                .providerReference("BILL-2027-01-U1")
                .build();

        invoiceService.syncUtilityCharges(charge, "manager");

        ArgumentCaptor<Invoice> adjustmentCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(invoiceRepository).save(adjustmentCaptor.capture());
        Invoice adjustment = adjustmentCaptor.getValue();
        assertEquals(1, adjustment.getAdjustmentSequence());
        assertEquals(700L, adjustment.getAdjustmentOfInvoiceId());
        assertEquals(3, adjustment.getLines().size());
        assertEquals(new BigDecimal("1000.00"), adjustment.getLines().stream()
                .map(InvoiceLine::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    @Test
    void utilityChargesEnteredAfterUnpaidInvoiceUpdateItsExistingLines() {
        when(clock.withZone(any(ZoneId.class))).thenReturn(
                Clock.fixed(Instant.parse("2027-01-20T00:00:00Z"), ZoneOffset.UTC));
        when(userRepository.findByUsername("manager")).thenReturn(Optional.of(
                User.builder().id(1L).username("manager").role(UserRole.MANAGER).build()));

        Apartment apartment = Apartment.builder().id(88L).roomNumber("V2-U2").areaM2(new BigDecimal("42.00")).build();
        Invoice invoice = Invoice.builder()
                .id(800L)
                .apartment(apartment)
                .billedToPersonId(80L)
                .billingYear(2027)
                .billingMonth(1)
                .adjustmentSequence(0)
                .build();
        invoice.addLine(InvoiceLine.builder()
                .feeType(FeeType.builder().code(FeeType.CODE_SERVICE_FEE).name("Phí dịch vụ").build())
                .amount(new BigDecimal("1000.00"))
                .unitPriceSnapshot(new BigDecimal("1000.00"))
                .build());
        for (String code : List.of(
                FeeType.CODE_ELECTRICITY, FeeType.CODE_WATER, FeeType.CODE_INTERNET)) {
            invoice.addLine(InvoiceLine.builder()
                    .feeType(FeeType.builder().code(code).name(code).build())
                    .descriptionSnapshot(code)
                    .sourceReferenceSnapshot("UTILITY:" + code)
                    .quantitySnapshot(BigDecimal.ONE)
                    .unitLabelSnapshot("khoản")
                    .unitPriceSnapshot(BigDecimal.ZERO)
                    .amount(BigDecimal.ZERO)
                    .build());
        }
        when(invoiceRepository.findByApartment_IdAndBillingYearAndBillingMonthOrderByAdjustmentSequenceAsc(
                88L, 2027, 1)).thenReturn(List.of(invoice));

        UtilityCharge charge = UtilityCharge.builder()
                .apartment(apartment)
                .billingYear(2027)
                .billingMonth(1)
                .electricityAmount(new BigDecimal("450.00"))
                .waterAmount(new BigDecimal("150.00"))
                .internetAmount(new BigDecimal("250.00"))
                .build();

        invoiceService.syncUtilityCharges(charge, "manager");

        assertEquals(new BigDecimal("450.00"), invoice.getLines().get(1).getAmount());
        assertEquals(new BigDecimal("150.00"), invoice.getLines().get(2).getAmount());
        assertEquals(new BigDecimal("250.00"), invoice.getLines().get(3).getAmount());
        verify(invoiceRepository).save(invoice);
    }
}

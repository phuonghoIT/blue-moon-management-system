package com.example.demo;

import com.example.demo.entity.Apartment;
import com.example.demo.entity.ApartmentOwnership;
import com.example.demo.entity.FeeType;
import com.example.demo.entity.Invoice;
import com.example.demo.entity.InvoiceLine;
import com.example.demo.entity.People;
import com.example.demo.repository.ApartmentOwnershipRepository;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.FeeTypeRepository;
import com.example.demo.repository.InvoiceRepository;
import com.example.demo.repository.PaymentRepository;
import com.example.demo.repository.PeopleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class DemoApplicationTests {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private ApartmentRepository apartmentRepository;

    @Autowired
    private ApartmentOwnershipRepository apartmentOwnershipRepository;

    @Autowired
    private PeopleRepository peopleRepository;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private FeeTypeRepository feeTypeRepository;

    @Test
    void contextLoads() {
    }

    @Test
    @Transactional
    void paymentAdvisoryLockAcceptsBigintApartmentId() {
        assertThat(paymentRepository.lockForApartment(Long.MAX_VALUE)).isEqualTo(1);
    }

    @Test
    @Transactional
    void billableApartmentQueryRequiresOwnershipEffectiveAtBillingDate() {
        LocalDate billingDate = LocalDate.of(2026, 12, 1);
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Apartment ownedApartment = apartmentRepository.save(Apartment.builder()
                .roomNumber("V2-" + suffix)
                .floor(1)
                .areaM2(new BigDecimal("60.00"))
                .build());
        Apartment ownerlessApartment = apartmentRepository.save(Apartment.builder()
                .roomNumber("V2E-" + suffix)
                .floor(1)
                .areaM2(new BigDecimal("55.00"))
                .build());
        People owner = peopleRepository.save(People.builder()
                .fullName("V2 invoice test owner")
                .build());
        apartmentOwnershipRepository.save(ApartmentOwnership.builder()
                .person(owner)
                .apartment(ownedApartment)
                .validFrom(LocalDate.of(2026, 1, 1))
                .build());

        var billableOwners = apartmentOwnershipRepository.findBillableOwnersAt(billingDate);

        assertThat(billableOwners)
                .extracting(ownership -> ownership.getApartment().getId())
                .contains(ownedApartment.getId())
                .doesNotContain(ownerlessApartment.getId());
    }

    @Test
    @Transactional
    void residentCanReadOnlyInvoicesAddressedToTheirOwnershipOrCurrentResidence() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Apartment apartment = apartmentRepository.save(Apartment.builder()
                .roomNumber("OWN-" + suffix)
                .floor(1)
                .areaM2(new BigDecimal("45.00"))
                .build());
        People owner = peopleRepository.save(People.builder()
                .fullName("V2 invoice access owner")
                .build());
        FeeType feeType = feeTypeRepository.save(FeeType.builder()
                .code("V2_TEST_" + suffix.toUpperCase())
                .name("V2 test fee")
                .active(true)
                .build());
        Invoice invoice = Invoice.builder()
                .apartment(apartment)
                .billedToPersonId(owner.getId())
                .billedToNameSnapshot(owner.getFullName())
                .billingYear(2099)
                .billingMonth(12)
                .build();
        invoice.addLine(InvoiceLine.builder()
                .feeType(feeType)
                .quantitySnapshot(BigDecimal.ONE)
                .unitLabelSnapshot("khoản")
                .descriptionSnapshot("V2 test fee")
                .unitPriceSnapshot(new BigDecimal("100.00"))
                .amount(new BigDecimal("100.00"))
                .build());
        Invoice savedInvoice = invoiceRepository.saveAndFlush(invoice);
        invoiceRepository.saveAndFlush(Invoice.builder()
                .apartment(apartment)
                .billedToPersonId(owner.getId())
                .billedToNameSnapshot(owner.getFullName())
                .billingYear(2099)
                .billingMonth(12)
                .adjustmentSequence(1)
                .adjustmentOfInvoiceId(savedInvoice.getId())
                .build());

        var ownerInvoices = invoiceRepository.findMineForPerson(
                owner.getId(), java.util.List.of(-1L), 2099, 12, false, false, false, false, false,
                org.springframework.data.domain.PageRequest.of(0, 20));
        var anotherPersonsInvoices = invoiceRepository.findMineForPerson(
                owner.getId() + 100000L, java.util.List.of(-1L), 2099, 12, false, false, false, false, false,
                org.springframework.data.domain.PageRequest.of(0, 20));

        assertThat(ownerInvoices.getContent()).extracting(Invoice::getBilledToPersonId)
                .containsOnly(owner.getId());
        assertThat(ownerInvoices.getContent()).extracting(Invoice::getAdjustmentSequence)
                .contains(0, 1);
        assertThat(anotherPersonsInvoices.getContent()).isEmpty();
    }
}

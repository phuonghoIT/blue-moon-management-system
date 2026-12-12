package com.example.demo.service;

import com.example.demo.entity.InvoiceStatus;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.AuditLogRepository;
import com.example.demo.repository.FeeRateRepository;
import com.example.demo.repository.InvoiceLineRepository;
import com.example.demo.repository.InvoiceRepository;
import com.example.demo.repository.PaymentAllocationRepository;
import com.example.demo.repository.ResidentRepository;
import com.example.demo.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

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
    private ApartmentRepository apartmentRepository;
    @Mock
    private FeeRateRepository feeRateRepository;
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
        when(invoiceRepository.findFiltered(2026, 12, 42L, InvoiceStatus.PARTIAL, true, pageable))
                .thenReturn(Page.empty(pageable));

        invoiceService.getInvoices(2026, 12, 42L, InvoiceStatus.PARTIAL, true, 0, 25);

        verify(invoiceRepository).findFiltered(2026, 12, 42L, InvoiceStatus.PARTIAL, true, pageable);
    }
}
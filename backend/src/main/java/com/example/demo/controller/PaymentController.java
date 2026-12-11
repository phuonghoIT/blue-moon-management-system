package com.example.demo.controller;

import com.example.demo.dto.CreatePaymentRequestDTO;
import com.example.demo.dto.PageResponse;
import com.example.demo.dto.PayableItemsResponseDTO;
import com.example.demo.dto.PaymentResponseDTO;
import com.example.demo.service.PaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Validated
public class PaymentController {

    private final PaymentService paymentService;

    @GetMapping("/apartments/{apartmentId}/payable-items")
    @PreAuthorize("hasAnyRole('CASHIER', 'ACCOUNTANT', 'MANAGER')")
    public ResponseEntity<PayableItemsResponseDTO> getPayableItems(@PathVariable Long apartmentId) {
        return ResponseEntity.ok(paymentService.getPayableItems(apartmentId));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('CASHIER', 'ACCOUNTANT', 'MANAGER')")
    public ResponseEntity<PaymentResponseDTO> createPayment(
            @Valid @RequestBody CreatePaymentRequestDTO request,
            Authentication authentication) {
        PaymentResponseDTO response = paymentService.createPayment(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CASHIER', 'ACCOUNTANT', 'MANAGER')")
    public ResponseEntity<PageResponse<PaymentResponseDTO>> getPayments(
            @RequestParam(required = false) Long apartmentId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(paymentService.getPayments(apartmentId, fromDate, toDate, page, size));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CASHIER', 'ACCOUNTANT', 'MANAGER')")
    public ResponseEntity<PaymentResponseDTO> getPaymentById(@PathVariable Long id) {
        return ResponseEntity.ok(paymentService.getPaymentById(id));
    }

    @GetMapping("/{id}/receipt/pdf")
    @PreAuthorize("hasAnyRole('CASHIER', 'ACCOUNTANT', 'MANAGER')")
    public ResponseEntity<byte[]> exportReceiptPdf(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean download) {
        byte[] pdfBytes = paymentService.exportReceiptPdf(id);
        return buildPdfResponse(pdfBytes, "bien-lai-" + id + ".pdf", download);
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('RESIDENT')")
    public ResponseEntity<PageResponse<PaymentResponseDTO>> getMyPayments(
            Authentication authentication,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(
                paymentService.getMyPayments(authentication.getName(), fromDate, toDate, page, size));
    }

    @GetMapping("/mine/{id}")
    @PreAuthorize("hasRole('RESIDENT')")
    public ResponseEntity<PaymentResponseDTO> getMyPaymentById(
            Authentication authentication,
            @PathVariable Long id) {
        return ResponseEntity.ok(paymentService.getMyPaymentById(authentication.getName(), id));
    }

    @GetMapping("/mine/{id}/receipt/pdf")
    @PreAuthorize("hasRole('RESIDENT')")
    public ResponseEntity<byte[]> exportMyReceiptPdf(
            Authentication authentication,
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean download) {
        byte[] pdfBytes = paymentService.exportMyReceiptPdf(authentication.getName(), id);
        return buildPdfResponse(pdfBytes, "bien-lai-" + id + ".pdf", download);
    }

    private ResponseEntity<byte[]> buildPdfResponse(byte[] pdfBytes, String filename, boolean download) {
        ContentDisposition disposition = (download
                ? ContentDisposition.attachment()
                : ContentDisposition.inline())
                .filename(filename, StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(pdfBytes);
    }
}

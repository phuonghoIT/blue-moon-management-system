package com.example.demo.controller;

import com.example.demo.dto.FinancialReportResponseDTO;
import com.example.demo.service.FinancialReportService;
import com.example.demo.service.FinancialReportPdfService;
import com.example.demo.service.ResidentExportPdfService;
import com.example.demo.service.ResidentExportXlsxService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
@PreAuthorize("hasRole('MANAGER')")
public class ReportController {

    private final FinancialReportService financialReportService;
    private final FinancialReportPdfService financialReportPdfService;
    private final ResidentExportPdfService residentExportPdfService;
    private final ResidentExportXlsxService residentExportXlsxService;

    @GetMapping("/financial")
    public ResponseEntity<FinancialReportResponseDTO> getFinancialReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return ResponseEntity.ok(financialReportService.getReport(fromDate, toDate));
    }

    @GetMapping(value = "/financial/export.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> exportFinancialReportPdf(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        byte[] pdf = financialReportPdfService.exportReport(fromDate, toDate);
        String filename = "bao-cao-tai-chinh-" + fromDate + "-den-" + toDate + ".pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(filename, StandardCharsets.UTF_8).build().toString())
                .body(pdf);
    }

    @GetMapping(value = "/residents/export.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> exportResidentsPdf() {
        byte[] pdf = residentExportPdfService.exportCurrentResidents();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("danh-sach-nhan-khau.pdf", StandardCharsets.UTF_8).build().toString())
                .body(pdf);
    }

    @GetMapping(value = "/residents/export.xlsx",
            produces = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    public ResponseEntity<byte[]> exportResidentsXlsx() {
        byte[] xlsx = residentExportXlsxService.exportCurrentResidents();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("danh-sach-nhan-khau.xlsx", StandardCharsets.UTF_8).build().toString())
                .body(xlsx);
    }
}

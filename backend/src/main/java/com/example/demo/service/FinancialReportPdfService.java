package com.example.demo.service;

import com.example.demo.config.TimeConfig;
import com.example.demo.dto.FinancialReportResponseDTO;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
public class FinancialReportPdfService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final FinancialReportService financialReportService;
    private final byte[] regularFontBytes;
    private final byte[] boldFontBytes;

    public FinancialReportPdfService(FinancialReportService financialReportService) {
        this.financialReportService = financialReportService;
        this.regularFontBytes = loadFont("fonts/arial.ttf");
        this.boldFontBytes = loadFont("fonts/arialbd.ttf");
    }

    public byte[] exportReport(LocalDate fromDate, LocalDate toDate) {
        FinancialReportResponseDTO report = financialReportService.getReport(fromDate, toDate);
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 42, 42, 38, 38);
            PdfWriter.getInstance(document, output);
            document.open();

            BaseFont regular = BaseFont.createFont("arial.ttf", BaseFont.IDENTITY_H,
                    BaseFont.EMBEDDED, BaseFont.CACHED, regularFontBytes, null);
            BaseFont bold = BaseFont.createFont("arialbd.ttf", BaseFont.IDENTITY_H,
                    BaseFont.EMBEDDED, BaseFont.CACHED, boldFontBytes, null);
            Font titleFont = new Font(bold, 16, Font.NORMAL, new Color(23, 55, 47));
            Font subtitleFont = new Font(regular, 10, Font.NORMAL, new Color(90, 106, 98));
            Font headerFont = new Font(bold, 10, Font.NORMAL, Color.WHITE);
            Font labelFont = new Font(regular, 11, Font.NORMAL, Color.BLACK);
            Font valueFont = new Font(bold, 11, Font.NORMAL, Color.BLACK);

            Paragraph title = new Paragraph("BÁO CÁO TÀI CHÍNH", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(8);
            document.add(title);

            Paragraph period = new Paragraph(
                    "Kỳ báo cáo: " + formatDate(fromDate) + " – " + formatDate(toDate), subtitleFont);
            period.setAlignment(Element.ALIGN_CENTER);
            period.setSpacingAfter(6);
            document.add(period);

            Paragraph generatedAt = new Paragraph(
                    "Thời điểm xuất: " + java.time.OffsetDateTime.now(TimeConfig.ZONE)
                            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")),
                    subtitleFont);
            generatedAt.setAlignment(Element.ALIGN_CENTER);
            generatedAt.setSpacingAfter(22);
            document.add(generatedAt);

            PdfPTable table = new PdfPTable(new float[]{65, 35});
            table.setWidthPercentage(100);
            table.setHeaderRows(1);
            addCell(table, "CHỈ TIÊU", headerFont, Element.ALIGN_LEFT, true);
            addCell(table, "GIÁ TRỊ", headerFont, Element.ALIGN_RIGHT, true);
            addCell(table, "Tổng thu", labelFont, Element.ALIGN_LEFT, false);
            addCell(table, formatMoney(report.getTotalIncome()), valueFont, Element.ALIGN_RIGHT, false);
            addCell(table, "Số giao dịch thu", labelFont, Element.ALIGN_LEFT, false);
            addCell(table, formatCount(report.getReceiptCount()), valueFont, Element.ALIGN_RIGHT, false);
            addCell(table, "Tổng chi", labelFont, Element.ALIGN_LEFT, false);
            addCell(table, formatMoney(report.getTotalExpenses()), valueFont, Element.ALIGN_RIGHT, false);
            addCell(table, "Số khoản chi", labelFont, Element.ALIGN_LEFT, false);
            addCell(table, formatCount(report.getExpenseCount()), valueFont, Element.ALIGN_RIGHT, false);
            addCell(table, "Thuần trong kỳ (tổng thu − tổng chi)", labelFont, Element.ALIGN_LEFT, false);
            addCell(table, formatMoney(report.getNetAmount()), valueFont, Element.ALIGN_RIGHT, false);
            document.add(table);
            document.close();
            return output.toByteArray();
        } catch (DocumentException | IOException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Không thể xuất báo cáo tài chính PDF", exception);
        }
    }

    private String formatDate(LocalDate date) {
        return date.format(DATE_FORMAT);
    }

    private String formatMoney(java.math.BigDecimal amount) {
        NumberFormat formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
        formatter.setMinimumFractionDigits(0);
        formatter.setMaximumFractionDigits(2);
        return formatter.format(amount) + " VNĐ";
    }

    private String formatCount(long count) {
        return NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(count);
    }

    private byte[] loadFont(String path) {
        try (InputStream input = new ClassPathResource(path).getInputStream()) {
            return input.readAllBytes();
        } catch (IOException exception) {
            throw new IllegalStateException("Không thể nạp font PDF: " + path, exception);
        }
    }

    private void addCell(PdfPTable table, String text, Font font, int alignment, boolean header) {
        PdfPCell cell = new PdfPCell(new Phrase(text == null ? "" : text, font));
        cell.setHorizontalAlignment(alignment);
        cell.setPadding(9);
        if (header) {
            cell.setBackgroundColor(new Color(23, 55, 47));
        }
        table.addCell(cell);
    }
}

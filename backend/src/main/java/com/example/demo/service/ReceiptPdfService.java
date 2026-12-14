package com.example.demo.service;

import com.example.demo.config.TimeConfig;
import com.example.demo.dto.PaymentAllocationResponseDTO;
import com.example.demo.dto.PaymentResponseDTO;
import com.example.demo.entity.PaymentMethod;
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
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Dịch vụ kết xuất biên lai thu tiền ra định dạng PDF hỗ trợ đầy đủ tiếng Việt Unicode.
 */
@Service
public class ReceiptPdfService {

    private static final String FONT_REGULAR_PATH = "fonts/arial.ttf";
    private static final String FONT_BOLD_PATH = "fonts/arialbd.ttf";
    private static final DateTimeFormatter PAID_AT_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final byte[] regularFontBytes;
    private final byte[] boldFontBytes;

    public ReceiptPdfService() {
        this.regularFontBytes = loadFontBytes(FONT_REGULAR_PATH);
        this.boldFontBytes = loadFontBytes(FONT_BOLD_PATH);
    }

    public byte[] generateReceiptPdf(PaymentResponseDTO receipt) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 40, 40, 40, 40);
            PdfWriter.getInstance(document, out);
            document.open();

            BaseFont regularBase = BaseFont.createFont(
                    "arial.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED, BaseFont.CACHED, regularFontBytes, null);
            BaseFont boldBase = BaseFont.createFont(
                    "arialbd.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED, BaseFont.CACHED, boldFontBytes, null);

            Font titleFont = new Font(boldBase, 16, Font.NORMAL, new Color(22, 50, 92));
            Font orgFont = new Font(boldBase, 11, Font.NORMAL, Color.DARK_GRAY);
            Font labelBoldFont = new Font(boldBase, 10, Font.NORMAL, Color.BLACK);
            Font normalFont = new Font(regularBase, 10, Font.NORMAL, Color.BLACK);
            Font italicNoteFont = new Font(regularBase, 9, Font.ITALIC, Color.DARK_GRAY);
            Font headerCellFont = new Font(boldBase, 10, Font.NORMAL, Color.WHITE);

            Paragraph orgHeader = new Paragraph("BAN QUẢN LÝ CHUNG CƯ BLUEMOON", orgFont);
            orgHeader.setAlignment(Element.ALIGN_CENTER);
            document.add(orgHeader);

            Paragraph title = new Paragraph("BIÊN LAI THU TIỀN", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingBefore(6);
            title.setSpacingAfter(4);
            document.add(title);

            Paragraph receiptNo = new Paragraph("Số biên lai: " + safe(receipt.getReceiptNumber()), labelBoldFont);
            receiptNo.setAlignment(Element.ALIGN_CENTER);
            receiptNo.setSpacingAfter(14);
            document.add(receiptNo);

            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            infoTable.setWidths(new float[]{32f, 68f});
            infoTable.setSpacingAfter(12);

            addInfoRow(infoTable, "Căn hộ / Phòng:", safe(receipt.getRoomNumber()), labelBoldFont, normalFont);
            addInfoRow(infoTable, "Chủ sở hữu / Người nộp:", safe(receipt.getPayerName()), labelBoldFont, normalFont);
            addInfoRow(infoTable, "Hình thức thanh toán:", formatMethod(receipt.getPaymentMethod()), labelBoldFont, normalFont);
            String paidAtText = receipt.getPaidAt() != null
                    ? receipt.getPaidAt().atZoneSameInstant(TimeConfig.ZONE).format(PAID_AT_FORMATTER) + " (GMT+7)"
                    : "";
            addInfoRow(infoTable, "Thời gian thu:", paidAtText, labelBoldFont, normalFont);
            addInfoRow(infoTable, "Thủ quỹ thu tiền:", safe(receipt.getReceivedByName()), labelBoldFont, normalFont);
            if (receipt.getNote() != null && !receipt.getNote().isBlank()) {
                addInfoRow(infoTable, "Ghi chú:", receipt.getNote(), labelBoldFont, normalFont);
            }
            document.add(infoTable);

            PdfPTable detailTable = new PdfPTable(3);
            detailTable.setWidthPercentage(100);
            detailTable.setWidths(new float[]{10f, 62f, 28f});
            detailTable.setSpacingAfter(12);

            addTableHeader(detailTable, "STT", headerCellFont, Element.ALIGN_CENTER);
            addTableHeader(detailTable, "Nội dung khoản thu", headerCellFont, Element.ALIGN_LEFT);
            addTableHeader(detailTable, "Số tiền (VNĐ)", headerCellFont, Element.ALIGN_RIGHT);

            List<PaymentAllocationResponseDTO> allocations =
                    receipt.getAllocations() != null ? receipt.getAllocations() : List.of();
            for (int i = 0; i < allocations.size(); i++) {
                PaymentAllocationResponseDTO item = allocations.get(i);
                addTableCell(detailTable, String.valueOf(i + 1), normalFont, Element.ALIGN_CENTER);
                addTableCell(detailTable, formatAllocationDescription(item), normalFont, Element.ALIGN_LEFT);
                addTableCell(detailTable, formatCurrency(item.getAmount()), normalFont, Element.ALIGN_RIGHT);
            }

            PdfPCell totalLabelCell = new PdfPCell(new Phrase("Tổng cộng", labelBoldFont));
            totalLabelCell.setColspan(2);
            totalLabelCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totalLabelCell.setPadding(6);
            totalLabelCell.setBackgroundColor(new Color(242, 245, 249));
            detailTable.addCell(totalLabelCell);

            PdfPCell totalValueCell = new PdfPCell(new Phrase(formatCurrency(receipt.getTotalAmount()), labelBoldFont));
            totalValueCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totalValueCell.setPadding(6);
            totalValueCell.setBackgroundColor(new Color(242, 245, 249));
            detailTable.addCell(totalValueCell);

            document.add(detailTable);

            Paragraph words = new Paragraph();
            words.add(new Phrase("Tổng tiền bằng chữ: ", labelBoldFont));
            words.add(new Phrase(safe(receipt.getTotalAmountInWords()), italicNoteFont));
            words.setSpacingAfter(24);
            document.add(words);

            PdfPTable signTable = new PdfPTable(2);
            signTable.setWidthPercentage(100);
            signTable.setWidths(new float[]{50f, 50f});
            addSignatureCell(signTable, "Người nộp tiền", "(Ký, ghi rõ họ tên)", safe(receipt.getPayerName()), labelBoldFont, italicNoteFont, normalFont);
            addSignatureCell(signTable, "Thủ quỹ thu tiền", "(Ký, ghi rõ họ tên)", safe(receipt.getReceivedByName()), labelBoldFont, italicNoteFont, normalFont);
            document.add(signTable);

            document.close();
            return out.toByteArray();
        } catch (DocumentException | IOException ex) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Không thể tạo file PDF biên lai", ex);
        }
    }

    private byte[] loadFontBytes(String resourcePath) {
        try (InputStream is = new ClassPathResource(resourcePath).getInputStream()) {
            return is.readAllBytes();
        } catch (IOException ex) {
            throw new IllegalStateException("Không thể nạp font PDF: " + resourcePath, ex);
        }
    }

    private void addInfoRow(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, labelFont));
        c1.setBorder(PdfPCell.NO_BORDER);
        c1.setPadding(4);
        table.addCell(c1);

        PdfPCell c2 = new PdfPCell(new Phrase(value, valueFont));
        c2.setBorder(PdfPCell.NO_BORDER);
        c2.setPadding(4);
        table.addCell(c2);
    }

    private void addTableHeader(PdfPTable table, String text, Font font, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(align);
        cell.setPadding(7);
        cell.setBackgroundColor(new Color(22, 50, 92));
        table.addCell(cell);
    }

    private void addTableCell(PdfPTable table, String text, Font font, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(align);
        cell.setPadding(6);
        table.addCell(cell);
    }

    private void addSignatureCell(PdfPTable table,
                                  String roleTitle,
                                  String hint,
                                  String personName,
                                  Font boldFont,
                                  Font italicFont,
                                  Font normalFont) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(PdfPCell.NO_BORDER);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);

        Paragraph p1 = new Paragraph(roleTitle, boldFont);
        p1.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(p1);

        Paragraph p2 = new Paragraph(hint, italicFont);
        p2.setAlignment(Element.ALIGN_CENTER);
        p2.setSpacingAfter(36);
        cell.addElement(p2);

        Paragraph p3 = new Paragraph(personName, normalFont);
        p3.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(p3);

        table.addCell(cell);
    }

    private String formatMethod(PaymentMethod method) {
        if (method == null) {
            return "";
        }
        return switch (method) {
            case CASH -> "Tiền mặt";
            case BANK_TRANSFER -> "Chuyển khoản";
        };
    }

    private String formatAllocationDescription(PaymentAllocationResponseDTO item) {
        if ("INVOICE".equals(item.getItemType())) {
            String invoiceLabel = item.getAdjustmentSequence() != null && item.getAdjustmentSequence() > 0
                    ? String.format("Hóa đơn điều chỉnh #%d tháng %02d/%d (HĐ #%d)",
                            item.getAdjustmentSequence(), item.getBillingMonth(),
                            item.getBillingYear(), item.getInvoiceId())
                    : String.format("Hóa đơn tháng %02d/%d (HĐ #%d)",
                            item.getBillingMonth(), item.getBillingYear(), item.getInvoiceId());
            if (item.getInvoiceLines() == null || item.getInvoiceLines().isEmpty()) {
                return invoiceLabel;
            }
            String charges = item.getInvoiceLines().stream()
                    .map(line -> String.format("%s: %s VNĐ",
                            line.getFeeTypeName(), formatCurrency(line.getAmount())))
                    .collect(java.util.stream.Collectors.joining("; "));
            return invoiceLabel + "\nChi tiết: " + charges;
        }
        String name = item.getCampaignName() != null ? item.getCampaignName() : "Quỹ tự nguyện";
        return String.format("Đóng góp tự nguyện: %s", name);
    }

    private String formatCurrency(BigDecimal amount) {
        if (amount == null) {
            return "0";
        }
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.forLanguageTag("vi-VN"));
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        DecimalFormat formatter = new DecimalFormat("#,##0.##", symbols);
        return formatter.format(amount);
    }

    private String safe(String value) {
        return value != null ? value : "";
    }
}

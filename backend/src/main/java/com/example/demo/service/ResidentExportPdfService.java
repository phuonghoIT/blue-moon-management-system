package com.example.demo.service;

import com.example.demo.entity.Residencies;
import com.example.demo.repository.ResidentRepository;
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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.format.DateTimeFormatter;

@Service
public class ResidentExportPdfService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final ResidentRepository residentRepository;
    private final byte[] regularFontBytes;
    private final byte[] boldFontBytes;

    public ResidentExportPdfService(ResidentRepository residentRepository) {
        this.residentRepository = residentRepository;
        this.regularFontBytes = loadFont("fonts/arial.ttf");
        this.boldFontBytes = loadFont("fonts/arialbd.ttf");
    }

    @Transactional(readOnly = true)
    public byte[] exportCurrentResidents() {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4.rotate(), 28, 28, 30, 30);
            PdfWriter.getInstance(document, output);
            document.open();
            BaseFont regular = BaseFont.createFont("arial.ttf", BaseFont.IDENTITY_H,
                    BaseFont.EMBEDDED, BaseFont.CACHED, regularFontBytes, null);
            BaseFont bold = BaseFont.createFont("arialbd.ttf", BaseFont.IDENTITY_H,
                    BaseFont.EMBEDDED, BaseFont.CACHED, boldFontBytes, null);
            Font titleFont = new Font(bold, 14, Font.NORMAL, new Color(22, 50, 92));
            Font headerFont = new Font(bold, 9, Font.NORMAL, Color.WHITE);
            Font bodyFont = new Font(regular, 9, Font.NORMAL, Color.BLACK);

            Paragraph title = new Paragraph("DANH SÁCH NHÂN KHẨU ĐANG CƯ TRÚ", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(14);
            document.add(title);

            PdfPTable table = new PdfPTable(new float[]{12, 27, 16, 20, 25});
            table.setWidthPercentage(100);
            addCell(table, "Mã phòng", headerFont, Element.ALIGN_CENTER, true);
            addCell(table, "Họ và tên", headerFont, Element.ALIGN_LEFT, true);
            addCell(table, "Ngày sinh", headerFont, Element.ALIGN_CENTER, true);
            addCell(table, "CCCD", headerFont, Element.ALIGN_CENTER, true);
            addCell(table, "Tình trạng cư trú", headerFont, Element.ALIGN_LEFT, true);

            for (Residencies residency : residentRepository.findCurrentResidentsForExport()) {
                addCell(table, residency.getApartment().getRoomNumber(), bodyFont, Element.ALIGN_CENTER, false);
                addCell(table, residency.getPerson().getFullName(), bodyFont, Element.ALIGN_LEFT, false);
                addCell(table, residency.getPerson().getDateOfBirth() == null ? ""
                        : residency.getPerson().getDateOfBirth().format(DATE_FORMAT), bodyFont, Element.ALIGN_CENTER, false);
                addCell(table, residency.getPerson().getNationalId(), bodyFont, Element.ALIGN_CENTER, false);
                addCell(table, residency.getResidenceStatus().name(), bodyFont, Element.ALIGN_LEFT, false);
            }
            document.add(table);
            document.close();
            return output.toByteArray();
        } catch (DocumentException | IOException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Không thể xuất danh sách nhân khẩu", exception);
        }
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
        cell.setPadding(6);
        if (header) {
            cell.setBackgroundColor(new Color(22, 50, 92));
        }
        table.addCell(cell);
    }
}
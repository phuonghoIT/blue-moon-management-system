package com.example.demo.service;

import com.example.demo.entity.Residencies;
import com.example.demo.repository.ResidentRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class ResidentExportXlsxService {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final ResidentRepository residentRepository;

    @Transactional(readOnly = true)
    public byte[] exportCurrentResidents() {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Nhan khau");
            CellStyle headerStyle = createHeaderStyle(workbook);
            String[] headers = {"Ma phong", "Ho va ten", "Ngay sinh", "CCCD", "Tinh trang cu tru"};
            Row header = sheet.createRow(0);
            for (int index = 0; index < headers.length; index++) {
                Cell cell = header.createCell(index);
                cell.setCellValue(headers[index]);
                cell.setCellStyle(headerStyle);
            }

            int rowIndex = 1;
            for (Residencies residency : residentRepository.findCurrentResidentsForExport()) {
                Row row = sheet.createRow(rowIndex++);
                row.createCell(0).setCellValue(value(residency.getApartment().getRoomNumber()));
                row.createCell(1).setCellValue(value(residency.getPerson().getFullName()));
                row.createCell(2).setCellValue(residency.getPerson().getDateOfBirth() == null
                        ? "" : residency.getPerson().getDateOfBirth().format(DATE_FORMAT));
                row.createCell(3).setCellValue(value(residency.getPerson().getNationalId()));
                row.createCell(4).setCellValue(residency.getResidenceStatus() == null
                        ? "" : residency.getResidenceStatus().name());
            }

            for (int index = 0; index < headers.length; index++) {
                sheet.autoSizeColumn(index);
            }
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Không thể xuất danh sách nhân khẩu dạng XLSX", exception);
        }
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private String value(String value) {
        return value == null ? "" : value;
    }
}

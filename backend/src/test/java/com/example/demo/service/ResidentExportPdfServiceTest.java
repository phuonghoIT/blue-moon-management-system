package com.example.demo.service;

import com.example.demo.repository.ResidentRepository;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ResidentExportPdfServiceTest {

    @Test
    void exportsAValidPdfForAnEmptyCurrentResidentList() {
        ResidentRepository residentRepository = mock(ResidentRepository.class);
        when(residentRepository.findCurrentResidentsForExport()).thenReturn(List.of());

        byte[] pdf = new ResidentExportPdfService(residentRepository).exportCurrentResidents();

        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
    }
}
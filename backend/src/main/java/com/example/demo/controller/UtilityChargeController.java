package com.example.demo.controller;

import com.example.demo.dto.UtilityChargeRequestDTO;
import com.example.demo.dto.UtilityChargeResponseDTO;
import com.example.demo.service.UtilityChargeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/utility-charges")
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasRole('MANAGER')")
public class UtilityChargeController {

    private final UtilityChargeService utilityChargeService;

    @GetMapping
    public ResponseEntity<UtilityChargeResponseDTO> get(
            @RequestParam Long apartmentId,
            @RequestParam @Min(2000) @Max(2100) int year,
            @RequestParam @Min(1) @Max(12) int month) {
        return ResponseEntity.ok(utilityChargeService.get(apartmentId, year, month));
    }

    @PutMapping
    public ResponseEntity<UtilityChargeResponseDTO> save(
            @Valid @RequestBody UtilityChargeRequestDTO request,
            Authentication authentication) {
        return ResponseEntity.ok(utilityChargeService.save(request, authentication.getName()));
    }
}

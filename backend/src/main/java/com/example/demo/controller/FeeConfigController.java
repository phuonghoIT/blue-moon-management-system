package com.example.demo.controller;

import com.example.dto.*;
import com.example.service.FeeConfigService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/fee-configs")
@Validated
public class FeeConfigController {

    private final FeeConfigService feeConfigService;

    public FeeConfigController(FeeConfigService feeConfigService) {
        this.feeConfigService = feeConfigService;
    }

    @GetMapping("/current")
    @PreAuthorize("isAuthenticated()") // ASSUMPTION: Các role được phép xem chốt sau với PO
    public ResponseEntity<FeeConfigResponseDTO> getCurrent() {
        return ResponseEntity.ok(feeConfigService.getCurrent());
    }

    @PostMapping // Không có path "/"
    @PreAuthorize("hasRole('ACCOUNTANT')")
    public ResponseEntity<FeeConfigResponseDTO> create(@Valid @RequestBody FeeConfigRequestDTO req, Authentication auth) {
        FeeConfigResponseDTO response = feeConfigService.create(req, auth.getName());
        return ResponseEntity.created(URI.create("/api/fee-configs/current")).body(response);
    }

    @GetMapping("/history")
    @PreAuthorize("isAuthenticated()") // ASSUMPTION: Như getCurrent
    public ResponseEntity<PageResponse<FeeConfigHistoryResponseDTO>> getHistory(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(feeConfigService.getHistory(page, size));
    }
}
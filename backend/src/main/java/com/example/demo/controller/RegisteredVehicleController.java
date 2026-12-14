package com.example.demo.controller;

import com.example.demo.dto.CloseVehicleRequestDTO;
import com.example.demo.dto.RegisteredVehicleRequestDTO;
import com.example.demo.dto.RegisteredVehicleResponseDTO;
import com.example.demo.service.RegisteredVehicleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasRole('MANAGER')")
public class RegisteredVehicleController {

    private final RegisteredVehicleService vehicleService;

    @GetMapping
    public ResponseEntity<List<RegisteredVehicleResponseDTO>> getVehicles(
            @RequestParam(required = false) Long apartmentId) {
        return ResponseEntity.ok(vehicleService.getVehicles(apartmentId));
    }

    @PostMapping
    public ResponseEntity<RegisteredVehicleResponseDTO> register(
            @Valid @RequestBody RegisteredVehicleRequestDTO request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(vehicleService.register(request, authentication.getName()));
    }

    @PatchMapping("/{id}/close")
    public ResponseEntity<RegisteredVehicleResponseDTO> close(
            @PathVariable Long id,
            @RequestBody(required = false) CloseVehicleRequestDTO request,
            Authentication authentication) {
        return ResponseEntity.ok(vehicleService.close(
                id, request == null ? null : request.validTo(), authentication.getName()));
    }
}

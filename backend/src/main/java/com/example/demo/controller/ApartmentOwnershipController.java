package com.example.demo.controller;

import com.example.demo.dto.OwnershipCloseRequestDTO;
import com.example.demo.dto.OwnershipRequestDTO;
import com.example.demo.dto.OwnershipResponseDTO;
import com.example.demo.service.ApartmentOwnershipService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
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
@RequestMapping("/api/ownerships")
@RequiredArgsConstructor
@PreAuthorize("hasRole('MANAGER')")
public class ApartmentOwnershipController {
    private final ApartmentOwnershipService ownershipService;

    @GetMapping
    public ResponseEntity<List<OwnershipResponseDTO>> getOwnerships(
            @RequestParam(required = false) Long apartmentId,
            @RequestParam(required = false) Long personId) {
        return ResponseEntity.ok(ownershipService.getOwnerships(apartmentId, personId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OwnershipResponseDTO> getOwnership(@PathVariable Long id) {
        return ResponseEntity.ok(ownershipService.getOwnership(id));
    }

    @PostMapping
    public ResponseEntity<OwnershipResponseDTO> create(
            @Valid @RequestBody OwnershipRequestDTO request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ownershipService.create(request, authentication.getName()));
    }

    @PostMapping("/transfer")
    public ResponseEntity<OwnershipResponseDTO> transfer(
            @Valid @RequestBody OwnershipRequestDTO request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ownershipService.transfer(request, authentication.getName()));
    }

    @PatchMapping("/{id}/close")
    public ResponseEntity<OwnershipResponseDTO> close(
            @PathVariable Long id,
            @Valid @RequestBody OwnershipCloseRequestDTO request,
            Authentication authentication) {
        return ResponseEntity.ok(ownershipService.close(id, request, authentication.getName()));
    }
}

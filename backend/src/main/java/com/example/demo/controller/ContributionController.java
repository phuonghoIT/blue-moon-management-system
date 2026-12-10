package com.example.demo.controller;

import com.example.demo.dto.ContributionRequestDTO;
import com.example.demo.dto.ContributionResponseDTO;
import com.example.demo.dto.ContributionStatusRequestDTO;
import com.example.demo.service.ContributionService;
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
@RequiredArgsConstructor
@RequestMapping("/api/contributions")
public class ContributionController {

    private final ContributionService contributionService;

    @PostMapping
    @PreAuthorize("hasAnyRole('MANAGER', 'ACCOUNTANT', 'CASHIER')")
    public ResponseEntity<ContributionResponseDTO> createContribution(
            @Valid @RequestBody ContributionRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(contributionService.createContribution(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('MANAGER', 'ACCOUNTANT', 'CASHIER')")
    public ResponseEntity<List<ContributionResponseDTO>> getContributions(
            @RequestParam(required = false) Long campaignId,
            @RequestParam(required = false) Long apartmentId) {
        return ResponseEntity.ok(contributionService.getContributions(campaignId, apartmentId));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('RESIDENT')")
    public ResponseEntity<List<ContributionResponseDTO>> getMyContributions(
            Authentication authentication) {
        return ResponseEntity.ok(contributionService.getMyContributions(authentication.getName()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('MANAGER', 'ACCOUNTANT', 'CASHIER')")
    public ResponseEntity<ContributionResponseDTO> getContribution(@PathVariable Long id) {
        return ResponseEntity.ok(contributionService.getContribution(id));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('MANAGER', 'ACCOUNTANT', 'CASHIER')")
    public ResponseEntity<ContributionResponseDTO> updateContributionStatus(
            @PathVariable Long id,
            @Valid @RequestBody ContributionStatusRequestDTO request) {
        return ResponseEntity.ok(
                contributionService.updateContributionStatus(id, request.getStatus()));
    }
}
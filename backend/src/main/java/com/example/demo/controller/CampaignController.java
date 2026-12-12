package com.example.demo.controller;

import com.example.demo.dto.CampaignRequestDTO;
import com.example.demo.dto.CampaignResponseDTO;
import com.example.demo.dto.CampaignStatusRequestDTO;
import com.example.demo.entity.CampaignStatus;
import com.example.demo.service.CampaignService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;



@RestController
@RequiredArgsConstructor
@RequestMapping("/api/campaigns")
public class CampaignController {

    private final CampaignService campaignService;
    @PostMapping
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<CampaignResponseDTO> createCampaign(
            @Valid @RequestBody CampaignRequestDTO request) {
        CampaignResponseDTO result = campaignService.createCampaign(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }


    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('MANAGER', 'RESIDENT')")
    public ResponseEntity<CampaignResponseDTO> getCampaign(@PathVariable Long id) {
        return ResponseEntity.ok(campaignService.getCampaign(id));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('MANAGER', 'RESIDENT')")
    public ResponseEntity<List<CampaignResponseDTO>> getCampaigns(
            @RequestParam(required = false) CampaignStatus status) {
        return ResponseEntity.ok(campaignService.getCampaigns(status));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<CampaignResponseDTO> updateCampaignStatus(
            @PathVariable Long id,
            @Valid @RequestBody CampaignStatusRequestDTO request) {
        return ResponseEntity.ok(
                campaignService.updateCampaignStatus(id, request.getStatus()));
    }

    
    


}

package com.example.demo.controller;

import com.example.demo.dto.ResidentRequestDTO;
import com.example.demo.dto.ResidentResponseDTO;
import com.example.demo.service.ResidentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/api/residents")
@RequiredArgsConstructor
public class ResidentController {

    private final ResidentService residentService;

    @PostMapping
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<ResidentResponseDTO> createResident(
            @RequestBody ResidentRequestDTO dto, Authentication authentication) {
        var result = residentService.createResident(dto, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    @GetMapping
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<List<ResidentResponseDTO>> getAllResidents(
            @RequestParam(required = false) Long apartmentId) {
        List<ResidentResponseDTO> result = residentService.getAllActiveResidents(apartmentId);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('RESIDENT')")
    public ResponseEntity<List<ResidentResponseDTO>> getMyResidencies(Authentication authentication) {
        return ResponseEntity.ok(residentService.getMyCurrentResidencies(authentication.getName()));
    }


    @GetMapping("/{id}")
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<ResidentResponseDTO> getResident(@PathVariable Long id) {
        ResidentResponseDTO result = residentService.getResidents(id);
        return result != null ? ResponseEntity.ok(result) : ResponseEntity.notFound().build();
    }


    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<ResidentResponseDTO> updateResidentPartially(
            @PathVariable Long id,
            @RequestBody ResidentRequestDTO dto,
            Authentication authentication) {
        ResidentResponseDTO result = residentService.patchResident(id, dto, authentication.getName());
        return ResponseEntity.ok(result);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<Void> softDeleteResident(
            @PathVariable Long id, Authentication authentication){
        residentService.softDeleteResident(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }

}

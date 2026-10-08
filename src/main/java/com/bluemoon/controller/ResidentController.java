package com.bluemoon.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bluemoon.dto.ResidentDTO;
import com.bluemoon.service.ResidentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/residents")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ResidentController {

    private final ResidentService residentService;

    @GetMapping
    public ResponseEntity<List<ResidentDTO>> getAllResidents() {
        return ResponseEntity.ok(residentService.getAllResidents());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResidentDTO> getResidentById(@PathVariable Long id) {
        return ResponseEntity.ok(residentService.getResidentById(id));
    }

    @PostMapping
    public ResponseEntity<ResidentDTO> createResident(@Valid @RequestBody ResidentDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(residentService.createResident(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ResidentDTO> updateResident(
            @PathVariable Long id,
            @Valid @RequestBody ResidentDTO dto) {
        return ResponseEntity.ok(residentService.updateResident(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteResident(@PathVariable Long id) {
        residentService.deleteResident(id);
        return ResponseEntity.ok("Xóa cư dân thành công!");
    }
}

package com.example.demo.controller;

import com.example.demo.dto.ResidentRequestDTO;
import com.example.demo.dto.ResidentResponseDTO;
import com.example.demo.service.ResidentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/api/residents")
@RequiredArgsConstructor
public class ResidentController {

    private final ResidentService residentService;

    @PostMapping
    public ResponseEntity<ResidentResponseDTO> createResident(@RequestBody ResidentRequestDTO dto) {
        var result = residentService.createResident(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    @GetMapping
    public ResponseEntity<List<ResidentResponseDTO>> getAllResidents(
            @RequestParam(required = false) Long apartmentId) {
        List<ResidentResponseDTO> result = residentService.getAllActiveResidents(apartmentId);
        return ResponseEntity.ok(result);
    }


    @GetMapping("/{id}")
    public ResponseEntity<ResidentResponseDTO> getResident(@PathVariable Long id) {
        ResidentResponseDTO result = residentService.getResidents(id);
        return result != null ? ResponseEntity.ok(result) : ResponseEntity.notFound().build();
    }


    @PatchMapping("/{id}")
    public ResponseEntity<ResidentResponseDTO> updateResidentPartially(
            @PathVariable Long id,
            @RequestBody ResidentRequestDTO dto) {
        ResidentResponseDTO result = residentService.patchResident(id, dto);
        return ResponseEntity.ok(result);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> softDeleteResident(@PathVariable Long id){
        residentService.softDeleteResident(id);
        return ResponseEntity.noContent().build();
    }

}

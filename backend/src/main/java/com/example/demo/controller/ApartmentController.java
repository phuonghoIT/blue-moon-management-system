package com.example.demo.controller;

import com.example.demo.dto.ApartmentRequestDTO;
import com.example.demo.dto.ApartmentResponseDTO;
import com.example.demo.service.ApartmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;


@RestController
@RequestMapping("/api/apartments")
@RequiredArgsConstructor
public class ApartmentController {

    private final ApartmentService apartmentService;

    @PostMapping
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<ApartmentResponseDTO> createApartment(
            @RequestBody ApartmentRequestDTO dto) {
        ApartmentResponseDTO result = apartmentService.createApartment(dto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(result.getId())
                .toUri();
        return ResponseEntity.created(location).body(result);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('MANAGER', 'ACCOUNTANT', 'CASHIER')")
    public ResponseEntity<List<ApartmentResponseDTO>> getAllApartments() {
        List<ApartmentResponseDTO> result = apartmentService.getAllApartments();
        return ResponseEntity.ok(result);
    }

 
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('MANAGER', 'ACCOUNTANT', 'CASHIER')")
    public ResponseEntity<ApartmentResponseDTO> getApartment(@PathVariable Long id) {
        ApartmentResponseDTO result = apartmentService.getApartment(id);
        return ResponseEntity.ok(result);
    }


    @PutMapping("/{id}")
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<ApartmentResponseDTO> updateApartment(
            @PathVariable Long id,
            @RequestBody ApartmentRequestDTO dto) {
        ApartmentResponseDTO result = apartmentService.updateApartment(id, dto);
        return ResponseEntity.ok(result);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<Void> deleteApartment(@PathVariable Long id) {
        apartmentService.deleteApartment(id);
        return ResponseEntity.noContent().build();
    }

}

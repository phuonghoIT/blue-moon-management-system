package com.bluemoon.service;

import java.util.List;

import com.bluemoon.dto.ApartmentDTO;

public interface ApartmentService {
    List<ApartmentDTO> getAllApartments();
    ApartmentDTO getApartmentById(Long id);
    ApartmentDTO createApartment(ApartmentDTO dto);
    ApartmentDTO updateApartment(Long id, ApartmentDTO dto);
    void deleteApartment(Long id);
}
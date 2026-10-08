package com.bluemoon.service;

import java.util.List;

import com.bluemoon.dto.ResidentDTO;

public interface ResidentService {
    List<ResidentDTO> getAllResidents();
    List<ResidentDTO> getResidentsByApartment(Long apartmentId);
    ResidentDTO getResidentById(Long id);
    ResidentDTO createResident(ResidentDTO dto);
    ResidentDTO updateResident(Long id, ResidentDTO dto);
    void deleteResident(Long id);
}

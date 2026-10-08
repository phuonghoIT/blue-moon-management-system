package com.bluemoon.service.impl;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bluemoon.dto.ApartmentDTO;
import com.bluemoon.entity.Apartment;
import com.bluemoon.repository.ApartmentRepository;
import com.bluemoon.service.ApartmentService;

@Service
public class ApartmentServiceImpl implements ApartmentService {

    private final ApartmentRepository apartmentRepository;

    @Autowired
    public ApartmentServiceImpl(ApartmentRepository apartmentRepository) {
        this.apartmentRepository = apartmentRepository;
    }

    @Override
    public List<ApartmentDTO> getAllApartments() {
        return apartmentRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    public ApartmentDTO getApartmentById(Long id) {
        Apartment apartment = apartmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Khong tim thay can ho co ID: " + id));
        return mapToDTO(apartment);
    }

    @Override
    @Transactional
    public ApartmentDTO createApartment(ApartmentDTO dto) {
        if (apartmentRepository.existsByRoomNumber(dto.getRoomNumber())) {
            throw new RuntimeException("Phong so " + dto.getRoomNumber() + " da ton tai!");
        }

        Apartment apartment = new Apartment();
        apartment.setRoomNumber(dto.getRoomNumber());
        apartment.setFloor(dto.getFloor());
        apartment.setArea(dto.getArea());
        apartment.setRoomType(dto.getRoomType() != null ? dto.getRoomType() : "STANDARD");
        apartment.setStatus(dto.getStatus() != null ? dto.getStatus() : "VACANT");

        Apartment saved = apartmentRepository.save(apartment);
        return mapToDTO(saved);
    }

    @Override
    @Transactional
    public ApartmentDTO updateApartment(Long id, ApartmentDTO dto) {
        Apartment apartment = apartmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Khong tim thay can ho de cap nhat"));

        if (!apartment.getRoomNumber().equals(dto.getRoomNumber()) 
                && apartmentRepository.existsByRoomNumber(dto.getRoomNumber())) {
            throw new RuntimeException("Phong so " + dto.getRoomNumber() + " da ton tai!");
        }

        apartment.setRoomNumber(dto.getRoomNumber());
        apartment.setFloor(dto.getFloor());
        apartment.setArea(dto.getArea());
        apartment.setRoomType(dto.getRoomType());
        apartment.setStatus(dto.getStatus());

        Apartment updated = apartmentRepository.save(apartment);
        return mapToDTO(updated);
    }

    @Override
    @Transactional
    public void deleteApartment(Long id) {
        if (!apartmentRepository.existsById(id)) {
            throw new RuntimeException("Khong tim thay can ho de xoa");
        }
        apartmentRepository.deleteById(id);
    }

    private ApartmentDTO mapToDTO(Apartment entity) {
        return new ApartmentDTO(
                entity.getId(),
                entity.getRoomNumber(),
                entity.getFloor(),
                entity.getArea(),
                entity.getRoomType(),
                entity.getStatus(),
                entity.getCreatedAt()
        );
    }
}
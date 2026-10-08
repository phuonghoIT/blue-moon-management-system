package com.bluemoon.service.impl;

import com.bluemoon.exception.ConflictException;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.dto.ResidentDTO;
import com.bluemoon.entity.Apartment;
import com.bluemoon.entity.Resident;
import com.bluemoon.repository.ApartmentRepository;
import com.bluemoon.repository.ResidentRepository;
import com.bluemoon.service.ResidentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class ResidentServiceImpl implements ResidentService {

    private final ResidentRepository residentRepository;
    private final ApartmentRepository apartmentRepository;

    @Autowired
    public ResidentServiceImpl(ResidentRepository residentRepository, ApartmentRepository apartmentRepository) {
        this.residentRepository = residentRepository;
        this.apartmentRepository = apartmentRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResidentDTO> getAllResidents() {
        return residentRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResidentDTO> getResidentsByApartment(Long apartmentId) {
        if (!apartmentRepository.existsById(apartmentId)) {
            throw new ResourceNotFoundException("Không tìm thấy căn hộ có id " + apartmentId);
        }
        return residentRepository.findByApartment_Id(apartmentId).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ResidentDTO getResidentById(Long id) {
        return mapToDTO(findResident(id));
    }

    @Override
    @Transactional
    public ResidentDTO createResident(ResidentDTO dto) {
        if (dto.getNationalId() != null && residentRepository.existsByNationalId(dto.getNationalId())) {
            throw new ConflictException("Số CCCD " + dto.getNationalId() + " đã tồn tại!");
        }
        Apartment apartment = findApartment(dto.getApartmentId());
        boolean isHead = Boolean.TRUE.equals(dto.getIsHouseholdHead());
        if (isHead && residentRepository.existsByApartment_IdAndIsHouseholdHeadTrue(apartment.getId())) {
            throw new ConflictException("Căn hộ " + apartment.getRoomNumber() + " đã có chủ hộ!");
        }

        Resident resident = Resident.builder()
                .apartment(apartment)
                .fullName(dto.getFullName())
                .dateOfBirth(dto.getDateOfBirth())
                .gender(dto.getGender())
                .nationalId(dto.getNationalId())
                .phoneNumber(dto.getPhoneNumber())
                .isHouseholdHead(isHead)
                .relationshipWithHead(isHead ? "Chủ hộ" : dto.getRelationshipWithHead())
                .residenceStatus(dto.getResidenceStatus() != null ? dto.getResidenceStatus() : "PERMANENT")
                .build();

        Resident saved = residentRepository.save(resident);
        return mapToDTO(saved);
    }

    @Override
    @Transactional
    public ResidentDTO updateResident(Long id, ResidentDTO dto) {
        Resident resident = findResident(id);

        if (dto.getNationalId() != null
                && !Objects.equals(resident.getNationalId(), dto.getNationalId())
                && residentRepository.existsByNationalId(dto.getNationalId())) {
            throw new ConflictException("Số CCCD " + dto.getNationalId() + " đã tồn tại!");
        }

        Apartment apartment = resident.getApartment();
        if (!apartment.getId().equals(dto.getApartmentId())) {
            apartment = findApartment(dto.getApartmentId());
        }

        boolean isHead = Boolean.TRUE.equals(dto.getIsHouseholdHead());
        boolean wasHeadHere = Boolean.TRUE.equals(resident.getIsHouseholdHead())
                && resident.getApartment().getId().equals(apartment.getId());
        if (isHead && !wasHeadHere && residentRepository.existsByApartment_IdAndIsHouseholdHeadTrue(apartment.getId())) {
            throw new ConflictException("Căn hộ " + apartment.getRoomNumber() + " đã có chủ hộ!");
        }

        resident.setApartment(apartment);
        resident.setFullName(dto.getFullName());
        resident.setDateOfBirth(dto.getDateOfBirth());
        resident.setGender(dto.getGender());
        resident.setNationalId(dto.getNationalId());
        resident.setPhoneNumber(dto.getPhoneNumber());
        resident.setIsHouseholdHead(isHead);
        resident.setRelationshipWithHead(isHead ? "Chủ hộ" : dto.getRelationshipWithHead());
        resident.setResidenceStatus(dto.getResidenceStatus());

        Resident updated = residentRepository.save(resident);
        return mapToDTO(updated);
    }

    @Override
    @Transactional
    public void deleteResident(Long id) {
        if (!residentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Không tìm thấy cư dân để xóa");
        }
        residentRepository.deleteById(id);
    }

    private Resident findResident(Long id) {
        return residentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy cư dân có id " + id));
    }

    private Apartment findApartment(Long id) {
        return apartmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy căn hộ có id " + id));
    }

    private ResidentDTO mapToDTO(Resident entity) {
        return new ResidentDTO(
                entity.getId(),
                entity.getApartment().getId(),
                entity.getFullName(),
                entity.getDateOfBirth(),
                entity.getGender(),
                entity.getNationalId(),
                entity.getPhoneNumber(),
                entity.getIsHouseholdHead(),
                entity.getRelationshipWithHead(),
                entity.getResidenceStatus(),
                entity.getCreatedAt()
        );
    }
}

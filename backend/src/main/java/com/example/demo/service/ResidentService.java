package com.example.demo.service;

import com.example.demo.dto.ResidentRequestDTO;
import com.example.demo.dto.ResidentResponseDTO;
import com.example.demo.entity.ResidenceStatus;
import com.example.demo.entity.Resident;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.ResidentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ResidentService {

    private final ResidentRepository residentRepository;
    private final ApartmentRepository apartmentRepository;

    @Transactional
    public ResidentResponseDTO createResident(ResidentRequestDTO requestDTO) {
        if (requestDTO.getFullName() == null || requestDTO.getFullName().isBlank()
                || requestDTO.getRelationshipWithHead() == null
                || requestDTO.getRelationshipWithHead().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Họ tên và quan hệ với chủ hộ không được để trống");
        }

        Resident resident = Resident.builder()
                .apartment(requestDTO.getApartmentId() == null ? null :
                        apartmentRepository.findById(requestDTO.getApartmentId())
                                .orElseThrow(() -> new ResourceNotFoundException(
                                        "Không tìm thấy căn hộ với ID: " + requestDTO.getApartmentId())))
                .fullName(requestDTO.getFullName())
                .nationalId(requestDTO.getNationalId())
                .dateOfBirth(requestDTO.getDateOfBirth())
                .gender(requestDTO.getGender())
                .phoneNumber(requestDTO.getPhoneNumber())
                .relationshipWithHead(requestDTO.getRelationshipWithHead())
                .isHouseholdHead(requestDTO.getIsHouseholdHead() != null
                        ? requestDTO.getIsHouseholdHead() : false)
                .residenceStatus(requestDTO.getResidenceStatus() != null
                        ? requestDTO.getResidenceStatus() : ResidenceStatus.PERMANENT)
                .build();

        if (resident.getNationalId() != null
                && residentRepository.findByNationalId(resident.getNationalId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Số CCCD đã được sử dụng");
        }

        return mapToDTO(residentRepository.save(resident));
    }

    // Lay 1 list residents
    public List<ResidentResponseDTO> getAllActiveResidents(Long apartmentId) {
        List<Resident> residents;

        // Nếu client truyền apartmentId thì lọc theo căn hộ, ngược lại lấy toàn bộ
        if (apartmentId != null) {
            residents = residentRepository.findByApartmentIdAndResidenceStatusNot(apartmentId, ResidenceStatus.MOVED_OUT);
        } else {
            residents = residentRepository.findByResidenceStatusNot(ResidenceStatus.MOVED_OUT);
        }

        return residents.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public ResidentResponseDTO getResidents(Long id){
        return residentRepository.findById(id).map(this::mapToDTO).orElse(null);
    }


    @Transactional
    public ResidentResponseDTO patchResident(Long id, ResidentRequestDTO requestDTO) {
        Resident resident = residentRepository.findById(id)
                .filter(r -> r.getResidenceStatus() != ResidenceStatus.MOVED_OUT)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy cư dân với ID: " + id));

        // Chỉ cập nhật các trường được phép sửa nếu client có truyền giá trị (khác null)
        if (requestDTO.getFullName() != null) {
            resident.setFullName(requestDTO.getFullName());
        }
        if (requestDTO.getDateOfBirth() != null) {
            resident.setDateOfBirth(requestDTO.getDateOfBirth());
        }
        if (requestDTO.getGender() != null) {
            resident.setGender(requestDTO.getGender());
        }
        if (requestDTO.getPhoneNumber() != null) {
            resident.setPhoneNumber(requestDTO.getPhoneNumber());
        }
        if (requestDTO.getRelationshipWithHead() != null) {
            resident.setRelationshipWithHead(requestDTO.getRelationshipWithHead());
        }
        if (requestDTO.getIsHouseholdHead() != null) {
            resident.setIsHouseholdHead(requestDTO.getIsHouseholdHead());
        }
        if (requestDTO.getResidenceStatus() != null) {
            resident.setResidenceStatus(requestDTO.getResidenceStatus());
        }

        // Không set nationalId hay apartmentId để bảo vệ các trường bất biến

        Resident updated = residentRepository.save(resident);
        return mapToDTO(updated);
    }


    public void softDeleteResident(Long id){
        Resident resident = residentRepository.findById(id)
                .filter(r -> r.getResidenceStatus() != ResidenceStatus.MOVED_OUT)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy cư dân với ID: " + id));
        resident.setResidenceStatus(ResidenceStatus.MOVED_OUT);
        residentRepository.save(resident);
    }







    private ResidentResponseDTO mapToDTO(Resident resident) {
        return ResidentResponseDTO.builder()
                .id(resident.getId())
                .apartmentId(resident.getApartment() != null ? resident.getApartment().getId() : null)
                .fullName(resident.getFullName())
                .nationalId(resident.getNationalId())
                .dateOfBirth(resident.getDateOfBirth())
                .gender(resident.getGender())
                .phoneNumber(resident.getPhoneNumber())
                .relationshipWithHead(resident.getRelationshipWithHead())
                .isHouseholdHead(resident.getIsHouseholdHead())
                .residenceStatus(resident.getResidenceStatus())
                .createdAt(resident.getCreatedAt())
                .build();
    }
}

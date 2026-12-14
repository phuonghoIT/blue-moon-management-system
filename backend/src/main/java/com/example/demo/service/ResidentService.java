package com.example.demo.service;

import com.example.demo.dto.ResidentRequestDTO;
import com.example.demo.dto.ResidentResponseDTO;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.AuditLog;
import com.example.demo.entity.People;
import com.example.demo.entity.ResidenceStatus;
import com.example.demo.entity.Residencies;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.AuditLogRepository;
import com.example.demo.repository.PeopleRepository;
import com.example.demo.repository.ResidentRepository;
import com.example.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ResidentService {

    private static final String ENTITY_TYPE_RESIDENCY = "RESIDENCY";
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final ResidentRepository residentRepository;
    private final ApartmentRepository apartmentRepository;
    private final PeopleRepository peopleRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;

    @Transactional
    public ResidentResponseDTO createResident(ResidentRequestDTO requestDTO, String actorUsername) {
        if (requestDTO.getFullName() == null || requestDTO.getFullName().isBlank()
                || requestDTO.getRelationshipWithHead() == null
            || requestDTO.getRelationshipWithHead().isBlank()
            || requestDTO.getApartmentId() == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Họ tên, quan hệ với chủ hộ và căn hộ không được để trống");
        }

        Apartment apartment = apartmentRepository.findById(requestDTO.getApartmentId())
            .orElseThrow(() -> new ResourceNotFoundException(
                "Không tìm thấy căn hộ với ID: " + requestDTO.getApartmentId()));

        String nationalId = normalizeNationalId(requestDTO.getNationalId());
        People person = nationalId == null
            ? null
            : peopleRepository.findByNationalId(nationalId).orElse(null);

        if (person != null && residentRepository
            .existsByPerson_IdAndValidToIsNullAndResidenceStatusNot(
                person.getId(), ResidenceStatus.MOVED_OUT)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Cư dân đã có thông tin cư trú đang hiệu lực");
        }

        if (Boolean.TRUE.equals(requestDTO.getIsHouseholdHead())
            && requestDTO.getResidenceStatus() != ResidenceStatus.MOVED_OUT
            && residentRepository
                .existsByApartment_IdAndIsHouseholdHeadTrueAndValidToIsNullAndResidenceStatusNot(
                    apartment.getId(), ResidenceStatus.MOVED_OUT)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Căn hộ đã có chủ hộ đang hiệu lực");
        }

        if (person == null) {
            person = People.builder()
                .fullName(requestDTO.getFullName().trim())
                .nationalId(nationalId)
                .dateOfBirth(requestDTO.getDateOfBirth())
                .gender(requestDTO.getGender())
                .phoneNumber(requestDTO.getPhoneNumber())
                .build();
        } else {
            updatePersonProfile(person, requestDTO);
        }
        person = peopleRepository.save(person);

        ResidenceStatus residenceStatus = requestDTO.getResidenceStatus() == null
            ? ResidenceStatus.PERMANENT
            : requestDTO.getResidenceStatus();
        LocalDate validFrom = LocalDate.now();

        Residencies resident = Residencies.builder()
            .person(person)
            .apartment(apartment)
                .relationshipWithHead(requestDTO.getRelationshipWithHead())
                .isHouseholdHead(requestDTO.getIsHouseholdHead() != null
                        ? requestDTO.getIsHouseholdHead() : false)
            .residenceStatus(residenceStatus)
            .validFrom(validFrom)
            .validTo(residenceStatus == ResidenceStatus.MOVED_OUT ? validFrom : null)
                .build();

        Residencies saved = residentRepository.save(resident);
        saveAudit(actorUsername, saved, AuditLog.ACTION_CREATE, null, auditValues(saved));
        return mapToDTO(saved);
    }

    // Lay 1 list residents
    public List<ResidentResponseDTO> getAllActiveResidents(Long apartmentId) {
        List<Residencies> residents;

        // Nếu client truyền apartmentId thì lọc theo căn hộ, ngược lại lấy toàn bộ
        if (apartmentId != null) {
            residents = residentRepository.findByApartment_IdAndValidToIsNullAndResidenceStatusNot(
                    apartmentId, ResidenceStatus.MOVED_OUT);
        } else {
            residents = residentRepository.findByValidToIsNullAndResidenceStatusNot(
                    ResidenceStatus.MOVED_OUT);
        }

        return residents.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

            @Transactional(readOnly = true)
            public List<ResidentResponseDTO> getMyCurrentResidencies(String username) {
            var user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Tài khoản không hợp lệ"));
            if (user.getPerson() == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Tài khoản chưa được liên kết với hồ sơ cư dân");
            }
            return residentRepository.findByPerson_IdAndValidToIsNullAndResidenceStatusNot(
                    user.getPerson().getId(), ResidenceStatus.MOVED_OUT)
                .stream()
                .map(this::mapToDTO)
                .toList();
            }

    public ResidentResponseDTO getResidents(Long id) {
        return residentRepository.findById(id).map(this::mapToDTO).orElse(null);
    }


    @Transactional
    public ResidentResponseDTO patchResident(Long id, ResidentRequestDTO requestDTO, String actorUsername) {
        Residencies resident = residentRepository
                .findByIdAndValidToIsNullAndResidenceStatusNot(id, ResidenceStatus.MOVED_OUT)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy cư dân với ID: " + id));

        Map<String, Object> oldValues = auditValues(resident);

        if (requestDTO.getFullName() != null) {
            resident.getPerson().setFullName(requestDTO.getFullName().trim());
        }
        if (requestDTO.getDateOfBirth() != null) {
            resident.getPerson().setDateOfBirth(requestDTO.getDateOfBirth());
        }
        if (requestDTO.getGender() != null) {
            resident.getPerson().setGender(requestDTO.getGender());
        }
        if (requestDTO.getPhoneNumber() != null) {
            resident.getPerson().setPhoneNumber(requestDTO.getPhoneNumber());
        }

        if (requestDTO.getRelationshipWithHead() != null) {
            resident.setRelationshipWithHead(requestDTO.getRelationshipWithHead());
        }
        if (requestDTO.getIsHouseholdHead() != null) {
            if (requestDTO.getIsHouseholdHead()
                    && !Boolean.TRUE.equals(resident.getIsHouseholdHead())
                    && residentRepository
                            .existsByApartment_IdAndIsHouseholdHeadTrueAndValidToIsNullAndResidenceStatusNot(
                                    resident.getApartment().getId(), ResidenceStatus.MOVED_OUT)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Căn hộ đã có chủ hộ đang hiệu lực");
            }
            resident.setIsHouseholdHead(requestDTO.getIsHouseholdHead());
        }
        if (requestDTO.getResidenceStatus() != null) {
            resident.setResidenceStatus(requestDTO.getResidenceStatus());
            if (requestDTO.getResidenceStatus() == ResidenceStatus.MOVED_OUT) {
                resident.setValidTo(LocalDate.now());
            }
        }

        peopleRepository.save(resident.getPerson());
        Residencies updated = residentRepository.save(resident);
        saveAudit(actorUsername, updated, AuditLog.ACTION_UPDATE, oldValues, auditValues(updated));
        return mapToDTO(updated);
    }

    @Transactional
    public void softDeleteResident(Long id, String actorUsername) {
        Residencies resident = residentRepository
                .findByIdAndValidToIsNullAndResidenceStatusNot(id, ResidenceStatus.MOVED_OUT)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy cư dân với ID: " + id));
        Map<String, Object> oldValues = auditValues(resident);
        resident.setResidenceStatus(ResidenceStatus.MOVED_OUT);
        resident.setValidTo(LocalDate.now());
        Residencies updated = residentRepository.save(resident);
        saveAudit(actorUsername, updated, AuditLog.ACTION_DELETE, oldValues, auditValues(updated));
    }

    private Map<String, Object> auditValues(Residencies residency) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("residencyId", residency.getId());
        values.put("personId", residency.getPerson().getId());
        values.put("apartmentId", residency.getApartment().getId());
        values.put("fullName", residency.getPerson().getFullName());
        values.put("dateOfBirth", residency.getPerson().getDateOfBirth() == null
                ? null : residency.getPerson().getDateOfBirth().toString());
        values.put("gender", residency.getPerson().getGender() == null
                ? null : residency.getPerson().getGender().name());
        values.put("phoneNumber", residency.getPerson().getPhoneNumber());
        values.put("relationshipWithHead", residency.getRelationshipWithHead());
        values.put("isHouseholdHead", residency.getIsHouseholdHead());
        values.put("residenceStatus", residency.getResidenceStatus() == null
                ? null : residency.getResidenceStatus().name());
        values.put("validFrom", residency.getValidFrom() == null
                ? null : residency.getValidFrom().toString());
        values.put("validTo", residency.getValidTo() == null
                ? null : residency.getValidTo().toString());
        return values;
    }

    private void saveAudit(String actorUsername, Residencies residency, String action,
                           Map<String, Object> oldValues, Map<String, Object> newValues) {
        Long actorUserId = actorUsername == null ? null
                : userRepository.findByUsername(actorUsername).map(user -> user.getId()).orElse(null);
        auditLogRepository.save(AuditLog.builder()
                .actorUserId(actorUserId)
                .entityType(ENTITY_TYPE_RESIDENCY)
                .entityId(residency.getId())
                .action(action)
                .oldValues(oldValues)
                .newValues(newValues)
                .createdAt(OffsetDateTime.now(ZONE))
                .build());
    }

    private void updatePersonProfile(People person, ResidentRequestDTO requestDTO) {
        person.setFullName(requestDTO.getFullName().trim());
        if (requestDTO.getDateOfBirth() != null) {
            person.setDateOfBirth(requestDTO.getDateOfBirth());
        }
        if (requestDTO.getGender() != null) {
            person.setGender(requestDTO.getGender());
        }
        if (requestDTO.getPhoneNumber() != null) {
            person.setPhoneNumber(requestDTO.getPhoneNumber());
        }
    }

    private String normalizeNationalId(String nationalId) {
        if (nationalId == null || nationalId.isBlank()) {
            return null;
        }
        return nationalId.trim();
    }

    private ResidentResponseDTO mapToDTO(Residencies resident) {
        People person = resident.getPerson();
        return ResidentResponseDTO.builder()
                .id(resident.getId())
                .personId(person.getId())
                .apartmentId(resident.getApartment() != null ? resident.getApartment().getId() : null)
                .fullName(person.getFullName())
                .nationalId(person.getNationalId())
                .dateOfBirth(person.getDateOfBirth())
                .gender(person.getGender())
                .phoneNumber(person.getPhoneNumber())
                .relationshipWithHead(resident.getRelationshipWithHead())
                .isHouseholdHead(resident.getIsHouseholdHead())
                .residenceStatus(resident.getResidenceStatus())
                .createdAt(resident.getCreatedAt())
                .build();
    }
}

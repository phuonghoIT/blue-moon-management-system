package com.example.demo.service;

import com.example.demo.dto.OwnershipCloseRequestDTO;
import com.example.demo.dto.OwnershipRequestDTO;
import com.example.demo.dto.OwnershipResponseDTO;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.ApartmentOwnership;
import com.example.demo.entity.AuditLog;
import com.example.demo.entity.People;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ApartmentOwnershipRepository;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.AuditLogRepository;
import com.example.demo.repository.PeopleRepository;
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

@Service
@RequiredArgsConstructor
public class ApartmentOwnershipService {

    private static final String ENTITY_TYPE = "APARTMENT_OWNERSHIP";
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final ApartmentOwnershipRepository ownershipRepository;
    private final ApartmentRepository apartmentRepository;
    private final PeopleRepository peopleRepository;
    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<OwnershipResponseDTO> getOwnerships(Long apartmentId, Long personId) {
        List<ApartmentOwnership> ownerships;
        if (apartmentId != null && personId != null) {
            ownerships = ownershipRepository.findByApartment_IdAndPerson_IdOrderByValidFromDesc(
                    apartmentId, personId);
        } else if (apartmentId != null) {
            ownerships = ownershipRepository.findByApartment_IdOrderByValidFromDesc(apartmentId);
        } else if (personId != null) {
            ownerships = ownershipRepository.findByPerson_IdOrderByValidFromDesc(personId);
        } else {
            ownerships = ownershipRepository.findAllByOrderByValidFromDesc();
        }
        return ownerships.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public OwnershipResponseDTO getOwnership(Long id) {
        return toResponse(ownershipRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy ownership với ID: " + id)));
    }

    @Transactional
    public OwnershipResponseDTO create(OwnershipRequestDTO request, String actorUsername) {
        LocalDate validFrom = effectiveValidFrom(request.getValidFrom());
        Apartment apartment = findApartment(request.getApartmentId());
        People person = findPerson(request.getPersonId());
        if (ownershipRepository.findByApartment_IdAndValidToIsNull(apartment.getId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Căn hộ đã có chủ sở hữu hiện tại; dùng API chuyển chủ để thay đổi");
        }

        ApartmentOwnership ownership = ownershipRepository.save(ApartmentOwnership.builder()
                .apartment(apartment)
                .person(person)
                .validFrom(validFrom)
                .build());
        saveAudit(actorUsername, ownership, AuditLog.ACTION_CREATE, null, auditValues(ownership));
        return toResponse(ownership);
    }

    @Transactional
    public OwnershipResponseDTO transfer(OwnershipRequestDTO request, String actorUsername) {
        LocalDate validFrom = effectiveValidFrom(request.getValidFrom());
        Apartment apartment = findApartment(request.getApartmentId());
        People person = findPerson(request.getPersonId());
        ApartmentOwnership current = ownershipRepository
                .findByApartment_IdAndValidToIsNull(apartment.getId()).orElse(null);

        if (current != null) {
            if (!validFrom.isAfter(current.getValidFrom())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Ngày bắt đầu chủ sở hữu mới phải sau ngày bắt đầu hiện tại");
            }
            Map<String, Object> oldValues = auditValues(current);
            current.setValidTo(validFrom.minusDays(1));
            ApartmentOwnership closed = ownershipRepository.save(current);
            saveAudit(actorUsername, closed, AuditLog.ACTION_UPDATE, oldValues, auditValues(closed));
        }

        ApartmentOwnership next = ownershipRepository.save(ApartmentOwnership.builder()
                .apartment(apartment)
                .person(person)
                .validFrom(validFrom)
                .build());
        saveAudit(actorUsername, next, AuditLog.ACTION_CREATE, null, auditValues(next));
        return toResponse(next);
    }

    @Transactional
    public OwnershipResponseDTO close(Long id, OwnershipCloseRequestDTO request, String actorUsername) {
        ApartmentOwnership ownership = ownershipRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy ownership với ID: " + id));
        if (ownership.getValidTo() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ownership đã được đóng");
        }
        if (request.getValidTo().isBefore(ownership.getValidFrom())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ngày kết thúc không được trước ngày bắt đầu");
        }

        Map<String, Object> oldValues = auditValues(ownership);
        ownership.setValidTo(request.getValidTo());
        ApartmentOwnership saved = ownershipRepository.save(ownership);
        saveAudit(actorUsername, saved, AuditLog.ACTION_UPDATE, oldValues, auditValues(saved));
        return toResponse(saved);
    }

    private LocalDate effectiveValidFrom(LocalDate validFrom) {
        return validFrom == null ? LocalDate.now(ZONE) : validFrom;
    }

    private Apartment findApartment(Long id) {
        return apartmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy căn hộ với ID: " + id));
    }

    private People findPerson(Long id) {
        return peopleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người sở hữu với ID: " + id));
    }

    private OwnershipResponseDTO toResponse(ApartmentOwnership ownership) {
        return OwnershipResponseDTO.builder()
                .id(ownership.getId())
                .personId(ownership.getPerson().getId())
                .personName(ownership.getPerson().getFullName())
                .apartmentId(ownership.getApartment().getId())
                .roomNumber(ownership.getApartment().getRoomNumber())
                .validFrom(ownership.getValidFrom())
                .validTo(ownership.getValidTo())
                .createdAt(ownership.getCreatedAt())
                .build();
    }

    private Map<String, Object> auditValues(ApartmentOwnership ownership) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("ownershipId", ownership.getId());
        values.put("personId", ownership.getPerson().getId());
        values.put("apartmentId", ownership.getApartment().getId());
        values.put("validFrom", ownership.getValidFrom() == null
                ? null : ownership.getValidFrom().toString());
        values.put("validTo", ownership.getValidTo() == null
                ? null : ownership.getValidTo().toString());
        return values;
    }

    private void saveAudit(String actorUsername, ApartmentOwnership ownership, String action,
                           Map<String, Object> oldValues, Map<String, Object> newValues) {
        Long actorUserId = actorUsername == null ? null
                : userRepository.findByUsername(actorUsername).map(user -> user.getId()).orElse(null);
        auditLogRepository.save(AuditLog.builder()
                .actorUserId(actorUserId)
                .entityType(ENTITY_TYPE)
                .entityId(ownership.getId())
                .action(action)
                .oldValues(oldValues)
                .newValues(newValues)
                .createdAt(OffsetDateTime.now(ZONE))
                .build());
    }
}

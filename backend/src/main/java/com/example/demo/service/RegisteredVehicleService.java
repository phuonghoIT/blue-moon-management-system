package com.example.demo.service;

import com.example.demo.dto.RegisteredVehicleRequestDTO;
import com.example.demo.dto.RegisteredVehicleResponseDTO;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.AuditLog;
import com.example.demo.entity.RegisteredVehicle;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.AuditLogRepository;
import com.example.demo.repository.RegisteredVehicleRepository;
import com.example.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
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
public class RegisteredVehicleService {

    private static final String ENTITY_TYPE = "REGISTERED_VEHICLE";
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final RegisteredVehicleRepository vehicleRepository;
    private final ApartmentRepository apartmentRepository;
    private final InvoiceService invoiceService;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;

    @Transactional(readOnly = true)
    public List<RegisteredVehicleResponseDTO> getVehicles(Long apartmentId) {
        List<RegisteredVehicle> vehicles = apartmentId == null
                ? vehicleRepository.findAllByOrderByIdDesc()
                : vehicleRepository.findByApartment_IdOrderByValidToAscPlateNumberAsc(apartmentId);
        return vehicles.stream().map(this::toResponse).toList();
    }

    @Transactional
    public RegisteredVehicleResponseDTO register(RegisteredVehicleRequestDTO request, String actor) {
        Apartment apartment = apartmentRepository.findById(request.getApartmentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy căn hộ"));
        String plateNumber = request.getPlateNumber().trim().toUpperCase();
        if (vehicleRepository.existsByPlateNumberIgnoreCaseAndValidToIsNull(plateNumber)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Biển số xe đã được đăng ký");
        }

        RegisteredVehicle vehicle = RegisteredVehicle.builder()
                .apartment(apartment)
                .vehicleType(request.getVehicleType())
                .plateNumber(plateNumber)
                .validFrom(request.getValidFrom() != null ? request.getValidFrom() : LocalDate.now(ZONE))
                .build();
        try {
            vehicle = vehicleRepository.saveAndFlush(vehicle);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Biển số xe đã được đăng ký");
        }
        invoiceService.addVehicleRegistrationCharge(vehicle, actor);
        saveAudit(actor, vehicle, AuditLog.ACTION_CREATE, null, values(vehicle));
        return toResponse(vehicle);
    }

    @Transactional
    public RegisteredVehicleResponseDTO close(Long id, LocalDate requestedValidTo, String actor) {
        RegisteredVehicle vehicle = vehicleRepository.findByIdAndValidToIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Không tìm thấy xe đang đăng ký"));
        LocalDate validTo = requestedValidTo != null ? requestedValidTo : LocalDate.now(ZONE);
        if (validTo.isBefore(vehicle.getValidFrom())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ngày kết thúc không được trước ngày bắt đầu đăng ký");
        }
        Map<String, Object> oldValues = values(vehicle);
        vehicle.setValidTo(validTo);
        RegisteredVehicle saved = vehicleRepository.save(vehicle);
        saveAudit(actor, saved, AuditLog.ACTION_UPDATE, oldValues, values(saved));
        return toResponse(saved);
    }

    private RegisteredVehicleResponseDTO toResponse(RegisteredVehicle vehicle) {
        return new RegisteredVehicleResponseDTO(
                vehicle.getId(),
                vehicle.getApartment().getId(),
                vehicle.getApartment().getRoomNumber(),
                vehicle.getVehicleType(),
                vehicle.getPlateNumber(),
                vehicle.getValidFrom(),
                vehicle.getValidTo());
    }

    private Map<String, Object> values(RegisteredVehicle vehicle) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("vehicleId", vehicle.getId());
        values.put("apartmentId", vehicle.getApartment().getId());
        values.put("vehicleType", vehicle.getVehicleType().name());
        values.put("plateNumber", vehicle.getPlateNumber());
        values.put("validFrom", vehicle.getValidFrom().toString());
        values.put("validTo", vehicle.getValidTo() == null ? null : vehicle.getValidTo().toString());
        return values;
    }

    private void saveAudit(String actor, RegisteredVehicle vehicle, String action,
                           Map<String, Object> oldValues, Map<String, Object> newValues) {
        Long actorId = userRepository.findByUsername(actor).map(user -> user.getId()).orElse(null);
        auditLogRepository.save(AuditLog.builder()
                .actorUserId(actorId)
                .entityType(ENTITY_TYPE)
                .entityId(vehicle.getId())
                .action(action)
                .oldValues(oldValues)
                .newValues(newValues)
                .createdAt(OffsetDateTime.now(ZONE))
                .build());
    }
}

package com.example.demo.service;

import com.example.demo.dto.ApartmentRequestDTO;
import com.example.demo.dto.ApartmentResponseDTO;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.ApartmentRoomType;
import com.example.demo.entity.ApartmentStatus;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ApartmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ApartmentService {

    private static final int MAX_ROOM_NUMBER_LENGTH = 20;
    // Cột area_m2 là NUMERIC(10,2): tối đa 8 chữ số phần nguyên và 2 chữ số thập phân
    private static final int MAX_AREA_SCALE = 2;
    private static final BigDecimal MAX_AREA = new BigDecimal("99999999.99");

    private final ApartmentRepository apartmentRepository;

    @Transactional
    public ApartmentResponseDTO createApartment(ApartmentRequestDTO requestDTO) {
        validateRequest(requestDTO);

        if (apartmentRepository.existsByRoomNumber(requestDTO.getRoomNumber())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Số phòng đã tồn tại");
        }

        // Trạng thái không lưu thành cột mà suy ra từ cư trú: căn hộ mới chưa có cư dân nên luôn là EMPTY
        Apartment apartment = Apartment.builder()
                .roomNumber(requestDTO.getRoomNumber())
                .floor(requestDTO.getFloor())
                .areaM2(requestDTO.getAreaM2())
                .roomType(requestDTO.getRoomType() != null
                        ? requestDTO.getRoomType() : ApartmentRoomType.RESIDENTIAL)
                .build();

        return mapToDTO(saveCheckingDuplicate(apartment));
    }

    // Lay 1 list apartments, sắp theo tầng rồi số phòng để danh sách hiển thị ổn định
    @Transactional(readOnly = true)
    public List<ApartmentResponseDTO> getAllApartments() {
        return apartmentRepository.findAll(Sort.by("floor", "roomNumber")).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ApartmentResponseDTO getApartment(Long id) {
        return apartmentRepository.findById(id)
                .map(this::mapToDTO)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy căn hộ với ID: " + id));
    }

    @Transactional
    public ApartmentResponseDTO updateApartment(Long id, ApartmentRequestDTO requestDTO) {
        Apartment apartment = apartmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy căn hộ với ID: " + id));

        validateRequest(requestDTO);
        // PUT thay thế toàn bộ tài nguyên nên bắt buộc gửi đủ mọi trường
        if (requestDTO.getRoomType() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Loại phòng không được để trống");
        }

        // Số phòng không được trùng với căn hộ khác (bỏ qua chính căn hộ đang sửa)
        if (apartmentRepository.existsByRoomNumberAndIdNot(requestDTO.getRoomNumber(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Số phòng đã tồn tại");
        }

        apartment.setRoomNumber(requestDTO.getRoomNumber());
        apartment.setFloor(requestDTO.getFloor());
        apartment.setAreaM2(requestDTO.getAreaM2());
        apartment.setRoomType(requestDTO.getRoomType());

        return mapToDTO(saveCheckingDuplicate(apartment));
    }

    @Transactional
    public void deleteApartment(Long id) {
        Apartment apartment = apartmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy căn hộ với ID: " + id));

        if (apartment.getStatus() == ApartmentStatus.OCCUPIED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Không thể xóa căn hộ đang có cư dân sinh sống");
        }

        // Lịch sử cư trú, sở hữu và đóng góp phải được giữ lại (apartment_id ở các bảng này NOT NULL),
        // nên căn hộ đã phát sinh dữ liệu liên quan thì không được xóa
        if (!isEmpty(apartment.getResidents())
                || !isEmpty(apartment.getOwnershipHistory())
                || !isEmpty(apartment.getContributions())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Không thể xóa căn hộ đã có lịch sử cư trú, sở hữu hoặc đóng góp");
        }

        try {
            apartmentRepository.delete(apartment);
            // Flush ngay để ràng buộc khóa ngoại từ các bảng khác được kiểm tra trong method này
            apartmentRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Không thể xóa căn hộ đang được dữ liệu khác tham chiếu");
        }
    }

    /**
     * Lưu và flush ngay để ràng buộc unique của room_number được kiểm tra trong method này.
     * Hai request cùng số phòng gửi đồng thời có thể cùng qua bước existsBy...; khi đó DB
     * từ chối và ta trả 409 thay vì để lỗi 500 lọt ra ngoài.
     */
    private Apartment saveCheckingDuplicate(Apartment apartment) {
        try {
            return apartmentRepository.saveAndFlush(apartment);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Số phòng đã tồn tại");
        }
    }

    private void validateRequest(ApartmentRequestDTO requestDTO) {
        if (requestDTO.getRoomNumber() == null || requestDTO.getRoomNumber().isBlank()
                || requestDTO.getFloor() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Số phòng và tầng không được để trống");
        }
        // Bỏ khoảng trắng thừa để " A101" và "A101" được coi là cùng một phòng
        requestDTO.setRoomNumber(requestDTO.getRoomNumber().trim());
        // Cột room_number giới hạn 20 ký tự; kiểm tra trước để trả 400 thay vì lỗi DB bị báo nhầm là trùng
        if (requestDTO.getRoomNumber().length() > MAX_ROOM_NUMBER_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Số phòng không được vượt quá " + MAX_ROOM_NUMBER_LENGTH + " ký tự");
        }

        BigDecimal area = requestDTO.getAreaM2();
        if (area == null || area.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Diện tích phải lớn hơn 0");
        }
        if (area.stripTrailingZeros().scale() > MAX_AREA_SCALE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Diện tích chỉ được có tối đa " + MAX_AREA_SCALE + " chữ số thập phân");
        }
        if (area.compareTo(MAX_AREA) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Diện tích không được vượt quá " + MAX_AREA.toPlainString() + " m²");
        }
    }

    private static boolean isEmpty(Collection<?> collection) {
        return collection == null || collection.isEmpty();
    }

    private ApartmentResponseDTO mapToDTO(Apartment apartment) {
        return ApartmentResponseDTO.builder()
                .id(apartment.getId())
                .roomNumber(apartment.getRoomNumber())
                .floor(apartment.getFloor())
                .areaM2(apartment.getAreaM2())
                .roomType(apartment.getRoomType())
                .status(apartment.getStatus())
                .createdAt(apartment.getCreatedAt())
                .build();
    }
}

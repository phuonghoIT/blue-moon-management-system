package com.example.demo.service;

import com.example.demo.dto.ApartmentRequestDTO;
import com.example.demo.dto.ApartmentResponseDTO;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.ApartmentOwnership;
import com.example.demo.entity.ApartmentRoomType;
import com.example.demo.entity.ApartmentStatus;
import com.example.demo.entity.Contribution;
import com.example.demo.entity.ResidenceStatus;
import com.example.demo.entity.Residencies;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ApartmentRepository;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApartmentServiceTest {

    @Mock
    private ApartmentRepository apartmentRepository;

    @InjectMocks
    private ApartmentService apartmentService;

    // ===== Helpers =====

    private static final BigDecimal AREA = new BigDecimal("75.50");

    private ApartmentRequestDTO validRequest() {
        return ApartmentRequestDTO.builder()
                .roomNumber("A101")
                .floor(1)
                .areaM2(AREA)
                .build();
    }

    /** PUT bắt buộc gửi đủ cả 4 trường. */
    private ApartmentRequestDTO validPutRequest() {
        return ApartmentRequestDTO.builder()
                .roomNumber("A101")
                .floor(1)
                .areaM2(AREA)
                .roomType(ApartmentRoomType.RESIDENTIAL)
                .build();
    }

    private Apartment existingApartment(Long id) {
        return Apartment.builder()
                .id(id)
                .roomNumber("A101")
                .floor(1)
                .areaM2(AREA)
                .roomType(ApartmentRoomType.PENTHOUSE)
                .createdAt(LocalDateTime.of(2026, 10, 5, 10, 0))
                .build();
    }

    private Residencies currentResidency(Apartment apartment) {
        return Residencies.builder()
                .apartment(apartment)
                .relationshipWithHead("CHỦ HỘ")
                .residenceStatus(ResidenceStatus.PERMANENT)
                .validFrom(LocalDate.of(2026, 1, 1))
                .build();
    }

    private Residencies movedOutResidency(Apartment apartment) {
        return Residencies.builder()
                .apartment(apartment)
                .relationshipWithHead("CHỦ HỘ")
                .residenceStatus(ResidenceStatus.MOVED_OUT)
                .validFrom(LocalDate.of(2026, 1, 1))
                .validTo(LocalDate.of(2026, 6, 1))
                .build();
    }

    /** Giả lập saveAndFlush(): gán id nếu chưa có và trả lại chính entity được truyền vào. */
    private void stubSaveReturnsArgument() {
        when(apartmentRepository.saveAndFlush(any(Apartment.class))).thenAnswer(inv -> {
            Apartment a = inv.getArgument(0);
            if (a.getId() == null) {
                a.setId(1L);
            }
            return a;
        });
    }

    private void assertStatus(Throwable ex, HttpStatus expected) {
        assertThat(ex).isInstanceOf(ResponseStatusException.class);
        assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(expected);
    }

    // ===== POST =====

    @Nested
    class CreateApartment {

        @Test
        void taoMoi_statusEmpty_vaRoomTypeMacDinhResidential() {
            when(apartmentRepository.existsByRoomNumber("A101")).thenReturn(false);
            stubSaveReturnsArgument();

            ApartmentResponseDTO result = apartmentService.createApartment(validRequest());

            ArgumentCaptor<Apartment> captor = ArgumentCaptor.forClass(Apartment.class);
            verify(apartmentRepository).saveAndFlush(captor.capture());
            assertThat(captor.getValue().getRoomType()).isEqualTo(ApartmentRoomType.RESIDENTIAL);

            assertThat(result.getId()).isEqualTo(1L);
            assertThat(result.getRoomNumber()).isEqualTo("A101");
            assertThat(result.getFloor()).isEqualTo(1);
            assertThat(result.getAreaM2()).isEqualByComparingTo("75.5");
            assertThat(result.getStatus()).isEqualTo(ApartmentStatus.EMPTY);
            assertThat(result.getRoomType()).isEqualTo(ApartmentRoomType.RESIDENTIAL);
        }

        @Test
        void taoMoi_giuRoomTypeClientGui() {
            ApartmentRequestDTO request = validRequest();
            request.setRoomType(ApartmentRoomType.KIOT);
            when(apartmentRepository.existsByRoomNumber("A101")).thenReturn(false);
            stubSaveReturnsArgument();

            assertThat(apartmentService.createApartment(request).getRoomType())
                    .isEqualTo(ApartmentRoomType.KIOT);
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   "})
        void roomNumberRongHoacNull_tra400(String roomNumber) {
            ApartmentRequestDTO request = validRequest();
            request.setRoomNumber(roomNumber);

            assertStatus(catchThrowable(() -> apartmentService.createApartment(request)),
                    HttpStatus.BAD_REQUEST);
            verify(apartmentRepository, never()).saveAndFlush(any());
        }

        @Test
        void floorNull_tra400() {
            ApartmentRequestDTO request = validRequest();
            request.setFloor(null);

            assertStatus(catchThrowable(() -> apartmentService.createApartment(request)),
                    HttpStatus.BAD_REQUEST);
            verify(apartmentRepository, never()).saveAndFlush(any());
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"0", "0.00", "-1", "-75.5"})
        void areaNullHoacKhongDuong_tra400(String area) {
            ApartmentRequestDTO request = validRequest();
            request.setAreaM2(area == null ? null : new BigDecimal(area));

            assertStatus(catchThrowable(() -> apartmentService.createApartment(request)),
                    HttpStatus.BAD_REQUEST);
            verify(apartmentRepository, never()).saveAndFlush(any());
        }

        @Test
        void areaQua2ChuSoThapPhan_tra400() {
            ApartmentRequestDTO request = validRequest();
            request.setAreaM2(new BigDecimal("75.555"));

            assertStatus(catchThrowable(() -> apartmentService.createApartment(request)),
                    HttpStatus.BAD_REQUEST);
            verify(apartmentRepository, never()).saveAndFlush(any());
        }

        @Test
        void areaCoSo0ThuaODuoi_hopLe() {
            ApartmentRequestDTO request = validRequest();
            request.setAreaM2(new BigDecimal("75.500"));
            when(apartmentRepository.existsByRoomNumber("A101")).thenReturn(false);
            stubSaveReturnsArgument();

            assertThat(apartmentService.createApartment(request).getAreaM2()).isEqualByComparingTo("75.5");
        }

        @Test
        void areaVuotGioiHanCot_tra400() {
            ApartmentRequestDTO request = validRequest();
            request.setAreaM2(new BigDecimal("100000000"));

            assertStatus(catchThrowable(() -> apartmentService.createApartment(request)),
                    HttpStatus.BAD_REQUEST);
            verify(apartmentRepository, never()).saveAndFlush(any());
        }

        @Test
        void trungRoomNumber_tra409() {
            when(apartmentRepository.existsByRoomNumber("A101")).thenReturn(true);

            assertStatus(catchThrowable(() -> apartmentService.createApartment(validRequest())),
                    HttpStatus.CONFLICT);
            verify(apartmentRepository, never()).saveAndFlush(any());
        }

        @Test
        void roomNumberCoKhoangTrang_duocTrimTruocKhiKiemTraVaLuu() {
            ApartmentRequestDTO request = validRequest();
            request.setRoomNumber("  A101 ");
            when(apartmentRepository.existsByRoomNumber("A101")).thenReturn(false);
            stubSaveReturnsArgument();

            assertThat(apartmentService.createApartment(request).getRoomNumber()).isEqualTo("A101");
        }

        @Test
        void roomNumberCoKhoangTrang_trungSauKhiTrim_tra409() {
            ApartmentRequestDTO request = validRequest();
            request.setRoomNumber(" A101");
            when(apartmentRepository.existsByRoomNumber("A101")).thenReturn(true);

            assertStatus(catchThrowable(() -> apartmentService.createApartment(request)),
                    HttpStatus.CONFLICT);
            verify(apartmentRepository, never()).saveAndFlush(any());
        }

        @Test
        void roomNumberQua20KyTu_tra400() {
            ApartmentRequestDTO request = validRequest();
            request.setRoomNumber("A".repeat(21));

            assertStatus(catchThrowable(() -> apartmentService.createApartment(request)),
                    HttpStatus.BAD_REQUEST);
            verify(apartmentRepository, never()).saveAndFlush(any());
        }

        @Test
        void roomNumberDung20KyTu_hopLe() {
            ApartmentRequestDTO request = validRequest();
            request.setRoomNumber("A".repeat(20));
            when(apartmentRepository.existsByRoomNumber("A".repeat(20))).thenReturn(false);
            stubSaveReturnsArgument();

            assertThat(apartmentService.createApartment(request).getRoomNumber()).hasSize(20);
        }

        @Test
        void haiRequestDongThoi_dbChanUnique_tra409ThayVi500() {
            // existsBy... chưa thấy trùng, nhưng request kia đã insert trước -> DB từ chối
            when(apartmentRepository.existsByRoomNumber("A101")).thenReturn(false);
            when(apartmentRepository.saveAndFlush(any(Apartment.class)))
                    .thenThrow(new DataIntegrityViolationException("duplicate key room_number"));

            assertStatus(catchThrowable(() -> apartmentService.createApartment(validRequest())),
                    HttpStatus.CONFLICT);
        }
    }

    // ===== GET =====

    @Nested
    class GetApartments {

        @Test
        void layDanhSach_mapDayDuSangDTO() {
            Apartment a1 = existingApartment(1L);
            Apartment a2 = existingApartment(2L);
            a2.setRoomNumber("B202");
            when(apartmentRepository.findAll(any(Sort.class))).thenReturn(List.of(a1, a2));

            List<ApartmentResponseDTO> result = apartmentService.getAllApartments();

            assertThat(result).extracting(ApartmentResponseDTO::getRoomNumber)
                    .containsExactly("A101", "B202");
            assertThat(result.get(0).getCreatedAt()).isEqualTo(LocalDateTime.of(2026, 10, 5, 10, 0));
        }

        @Test
        void layDanhSachRong_traListRong() {
            when(apartmentRepository.findAll(any(Sort.class))).thenReturn(List.of());

            assertThat(apartmentService.getAllApartments()).isEmpty();
        }

        @Test
        void layDanhSach_sapXepTheoTangRoiSoPhong() {
            when(apartmentRepository.findAll(any(Sort.class))).thenReturn(List.of());

            apartmentService.getAllApartments();

            verify(apartmentRepository).findAll(Sort.by("floor", "roomNumber"));
        }

        @Test
        void layTheoId_tonTai_traDTO() {
            when(apartmentRepository.findById(1L)).thenReturn(Optional.of(existingApartment(1L)));

            assertThat(apartmentService.getApartment(1L).getId()).isEqualTo(1L);
        }

        @Test
        void layTheoId_khongTonTai_nemResourceNotFound() {
            when(apartmentRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> apartmentService.getApartment(99L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        void status_suyRaTuCuTruConHieuLuc() {
            Apartment occupied = existingApartment(1L);
            occupied.getResidents().add(currentResidency(occupied));
            Apartment onlyMovedOut = existingApartment(2L);
            onlyMovedOut.getResidents().add(movedOutResidency(onlyMovedOut));
            when(apartmentRepository.findAll(any(Sort.class))).thenReturn(List.of(occupied, onlyMovedOut));

            List<ApartmentResponseDTO> result = apartmentService.getAllApartments();

            assertThat(result).extracting(ApartmentResponseDTO::getStatus)
                    .containsExactly(ApartmentStatus.OCCUPIED, ApartmentStatus.EMPTY);
        }
    }

    // ===== PUT =====

    @Nested
    class UpdateApartment {

        @Test
        void khongTimThay_nemResourceNotFound() {
            when(apartmentRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> apartmentService.updateApartment(99L, validPutRequest()))
                    .isInstanceOf(ResourceNotFoundException.class);
            verify(apartmentRepository, never()).saveAndFlush(any());
        }

        @Test
        void capNhat_ghiDeToanBoTruong() {
            when(apartmentRepository.findById(1L)).thenReturn(Optional.of(existingApartment(1L)));
            when(apartmentRepository.existsByRoomNumberAndIdNot("C303", 1L)).thenReturn(false);
            stubSaveReturnsArgument();

            ApartmentRequestDTO request = ApartmentRequestDTO.builder()
                    .roomNumber("C303").floor(3).areaM2(new BigDecimal("90.25"))
                    .roomType(ApartmentRoomType.PODIUM)
                    .build();

            ApartmentResponseDTO result = apartmentService.updateApartment(1L, request);

            assertThat(result.getId()).isEqualTo(1L);
            assertThat(result.getRoomNumber()).isEqualTo("C303");
            assertThat(result.getFloor()).isEqualTo(3);
            assertThat(result.getAreaM2()).isEqualByComparingTo("90.25");
            assertThat(result.getRoomType()).isEqualTo(ApartmentRoomType.PODIUM);
            // createdAt không bị thay đổi khi cập nhật
            assertThat(result.getCreatedAt()).isEqualTo(LocalDateTime.of(2026, 10, 5, 10, 0));
        }

        @Test
        void thieuRoomType_tra400() {
            when(apartmentRepository.findById(1L)).thenReturn(Optional.of(existingApartment(1L)));
            ApartmentRequestDTO request = validPutRequest();
            request.setRoomType(null);

            assertStatus(catchThrowable(() -> apartmentService.updateApartment(1L, request)),
                    HttpStatus.BAD_REQUEST);
            verify(apartmentRepository, never()).saveAndFlush(any());
        }

        @Test
        void giuNguyenRoomNumberCuaChinhMinh_hopLe() {
            when(apartmentRepository.findById(1L)).thenReturn(Optional.of(existingApartment(1L)));
            // Chỉ kiểm tra trùng với căn hộ KHÁC (loại trừ id = 1)
            when(apartmentRepository.existsByRoomNumberAndIdNot("A101", 1L)).thenReturn(false);
            stubSaveReturnsArgument();

            assertThat(apartmentService.updateApartment(1L, validPutRequest()).getRoomNumber())
                    .isEqualTo("A101");
            verify(apartmentRepository, never()).existsByRoomNumber(anyString());
        }

        @Test
        void trungRoomNumberVoiCanHoKhac_tra409() {
            when(apartmentRepository.findById(2L)).thenReturn(Optional.of(existingApartment(2L)));
            when(apartmentRepository.existsByRoomNumberAndIdNot("A101", 2L)).thenReturn(true);

            assertStatus(catchThrowable(() -> apartmentService.updateApartment(2L, validPutRequest())),
                    HttpStatus.CONFLICT);
            verify(apartmentRepository, never()).saveAndFlush(any());
        }

        @Test
        void haiRequestDongThoi_dbChanUnique_tra409ThayVi500() {
            when(apartmentRepository.findById(1L)).thenReturn(Optional.of(existingApartment(1L)));
            when(apartmentRepository.existsByRoomNumberAndIdNot("A101", 1L)).thenReturn(false);
            when(apartmentRepository.saveAndFlush(any(Apartment.class)))
                    .thenThrow(new DataIntegrityViolationException("duplicate key room_number"));

            assertStatus(catchThrowable(() -> apartmentService.updateApartment(1L, validPutRequest())),
                    HttpStatus.CONFLICT);
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"0", "-10", "10.123"})
        void areaKhongHopLe_tra400(String area) {
            when(apartmentRepository.findById(1L)).thenReturn(Optional.of(existingApartment(1L)));
            ApartmentRequestDTO request = validPutRequest();
            request.setAreaM2(area == null ? null : new BigDecimal(area));

            assertStatus(catchThrowable(() -> apartmentService.updateApartment(1L, request)),
                    HttpStatus.BAD_REQUEST);
            verify(apartmentRepository, never()).saveAndFlush(any());
        }

        @Test
        void thieuRoomNumber_tra400() {
            when(apartmentRepository.findById(1L)).thenReturn(Optional.of(existingApartment(1L)));
            ApartmentRequestDTO request = validPutRequest();
            request.setRoomNumber(" ");

            assertStatus(catchThrowable(() -> apartmentService.updateApartment(1L, request)),
                    HttpStatus.BAD_REQUEST);
            verify(apartmentRepository, never()).saveAndFlush(any());
        }
    }

    // ===== DELETE =====

    @Nested
    class DeleteApartment {

        @Test
        void khongTimThay_nemResourceNotFound() {
            when(apartmentRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> apartmentService.deleteApartment(99L))
                    .isInstanceOf(ResourceNotFoundException.class);
            verify(apartmentRepository, never()).delete(any());
        }

        @Test
        void dangCoCuDan_tra409() {
            Apartment apartment = existingApartment(1L);
            apartment.getResidents().add(currentResidency(apartment));
            when(apartmentRepository.findById(1L)).thenReturn(Optional.of(apartment));

            assertStatus(catchThrowable(() -> apartmentService.deleteApartment(1L)), HttpStatus.CONFLICT);
            verify(apartmentRepository, never()).delete(any());
        }

        @Test
        void coLichSuCuTruDaChuyenDi_tra409_deGiuLichSu() {
            Apartment apartment = existingApartment(1L);
            apartment.getResidents().add(movedOutResidency(apartment));
            when(apartmentRepository.findById(1L)).thenReturn(Optional.of(apartment));

            assertStatus(catchThrowable(() -> apartmentService.deleteApartment(1L)), HttpStatus.CONFLICT);
            verify(apartmentRepository, never()).delete(any());
        }

        @Test
        void coLichSuSoHuu_tra409() {
            Apartment apartment = existingApartment(1L);
            apartment.getOwnershipHistory().add(ApartmentOwnership.builder().apartment(apartment).build());
            when(apartmentRepository.findById(1L)).thenReturn(Optional.of(apartment));

            assertStatus(catchThrowable(() -> apartmentService.deleteApartment(1L)), HttpStatus.CONFLICT);
            verify(apartmentRepository, never()).delete(any());
        }

        @Test
        void coDongGop_tra409() {
            Apartment apartment = existingApartment(1L);
            apartment.getContributions().add(Contribution.builder().apartment(apartment).build());
            when(apartmentRepository.findById(1L)).thenReturn(Optional.of(apartment));

            assertStatus(catchThrowable(() -> apartmentService.deleteApartment(1L)), HttpStatus.CONFLICT);
            verify(apartmentRepository, never()).delete(any());
        }

        @Test
        void chuaCoDuLieuLienQuan_xoaThanhCong() {
            Apartment apartment = existingApartment(1L);
            when(apartmentRepository.findById(1L)).thenReturn(Optional.of(apartment));

            apartmentService.deleteApartment(1L);

            verify(apartmentRepository).delete(apartment);
            verify(apartmentRepository).flush();
        }

        @Test
        void ownershipVaContributionsNull_vanXoaDuoc() {
            Apartment apartment = existingApartment(1L);
            apartment.setOwnershipHistory(null);
            apartment.setContributions(null);
            when(apartmentRepository.findById(1L)).thenReturn(Optional.of(apartment));

            apartmentService.deleteApartment(1L);

            verify(apartmentRepository).delete(apartment);
        }

        @Test
        void bangKhacConThamChieu_dbChanKhoaNgoai_tra409ThayVi500() {
            Apartment apartment = existingApartment(1L);
            when(apartmentRepository.findById(1L)).thenReturn(Optional.of(apartment));
            doThrow(new DataIntegrityViolationException("fk violation"))
                    .when(apartmentRepository).flush();

            assertStatus(catchThrowable(() -> apartmentService.deleteApartment(1L)), HttpStatus.CONFLICT);
        }
    }
}

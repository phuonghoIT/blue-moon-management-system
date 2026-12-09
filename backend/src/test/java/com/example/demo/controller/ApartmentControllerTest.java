package com.example.demo.controller;

import com.example.demo.entity.Apartment;
import com.example.demo.entity.ApartmentRoomType;
import com.example.demo.entity.ResidenceStatus;
import com.example.demo.entity.Residencies;
import com.example.demo.exception.GlobalExceptionHandler;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.service.ApartmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kiểm thử tầng HTTP của API căn hộ (PBI-01) theo hợp đồng trong docs/PBI_01_API.md:
 * mã trạng thái, header Location và body lỗi ErrorResponse. Dùng service thật với repository giả
 * nên không cần database.
 */
@ExtendWith(MockitoExtension.class)
class ApartmentControllerTest {

    private static final String BASE = "/api/apartments";

    @Mock
    private ApartmentRepository apartmentRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ApartmentController controller = new ApartmentController(new ApartmentService(apartmentRepository));
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private Apartment apartment(Long id, String roomNumber) {
        return Apartment.builder()
                .id(id)
                .roomNumber(roomNumber)
                .floor(1)
                .areaM2(new BigDecimal("75.50"))
                .roomType(ApartmentRoomType.RESIDENTIAL)
                .createdAt(LocalDateTime.of(2026, 12, 9, 10, 0))
                .build();
    }

    private void stubSaveAssignsId() {
        when(apartmentRepository.saveAndFlush(any(Apartment.class))).thenAnswer(inv -> {
            Apartment a = inv.getArgument(0);
            if (a.getId() == null) {
                a.setId(1L);
            }
            return a;
        });
    }

    // ===== POST =====

    @Test
    void post_hopLe_tra201KemLocationVaBodyCanHoMoi() throws Exception {
        stubSaveAssignsId();

        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomNumber\":\" A101 \",\"floor\":1,\"areaM2\":75.5}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/apartments/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.roomNumber").value("A101"))
                .andExpect(jsonPath("$.areaM2").value(75.5))
                .andExpect(jsonPath("$.roomType").value("RESIDENTIAL"))
                .andExpect(jsonPath("$.status").value("EMPTY"));
    }

    @Test
    void post_trungSoPhong_tra409VoiErrorConflict() throws Exception {
        when(apartmentRepository.existsByRoomNumber("A101")).thenReturn(true);

        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomNumber\":\"A101\",\"floor\":1,\"areaM2\":75.5}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CONFLICT"))
                .andExpect(jsonPath("$.message").value("Số phòng đã tồn tại"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.details", hasSize(0)));
    }

    @Test
    void post_dienTichKhongDuong_tra400VoiThongBaoTiengViet() throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomNumber\":\"A101\",\"floor\":1,\"areaM2\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").value("Diện tích phải lớn hơn 0"));
        verify(apartmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void post_roomTypeKhongHopLe_tra400() throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomNumber\":\"A101\",\"floor\":1,\"areaM2\":75.5,\"roomType\":\"VILLA\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Dữ liệu không hợp lệ"));
        verify(apartmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void post_bodyKhongPhaiJson_tra400() throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{roomNumber:"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.message").value("Body không phải JSON hợp lệ hoặc rỗng"));
    }

    // ===== GET =====

    @Test
    void getAll_tra200MangCanHoKemTrangThai() throws Exception {
        Apartment occupied = apartment(1L, "A101");
        occupied.getResidents().add(Residencies.builder()
                .apartment(occupied)
                .relationshipWithHead("CHỦ HỘ")
                .residenceStatus(ResidenceStatus.PERMANENT)
                .validFrom(LocalDate.of(2026, 1, 1))
                .build());
        when(apartmentRepository.findAll(any(Sort.class)))
                .thenReturn(List.of(occupied, apartment(2L, "A102")));

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].status").value("OCCUPIED"))
                .andExpect(jsonPath("$[1].status").value("EMPTY"));
    }

    @Test
    void getById_khongTonTai_tra404() throws Exception {
        when(apartmentRepository.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get(BASE + "/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Không tìm thấy căn hộ với ID: 99"));
    }

    // ===== PUT =====

    @Test
    void put_hopLe_tra200VoiDuLieuMoi() throws Exception {
        when(apartmentRepository.findById(1L)).thenReturn(Optional.of(apartment(1L, "A101")));
        stubSaveAssignsId();

        mockMvc.perform(put(BASE + "/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomNumber\":\"A101\",\"floor\":2,\"areaM2\":80.0,\"roomType\":\"PENTHOUSE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.floor").value(2))
                .andExpect(jsonPath("$.areaM2").value(80.0))
                .andExpect(jsonPath("$.roomType").value("PENTHOUSE"));
    }

    @Test
    void put_thieuRoomType_tra400() throws Exception {
        when(apartmentRepository.findById(1L)).thenReturn(Optional.of(apartment(1L, "A101")));

        mockMvc.perform(put(BASE + "/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomNumber\":\"A101\",\"floor\":1,\"areaM2\":80.0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Loại phòng không được để trống"));
    }

    // ===== DELETE =====

    @Test
    void delete_chuaCoDuLieuLienQuan_tra204KhongBody() throws Exception {
        when(apartmentRepository.findById(1L)).thenReturn(Optional.of(apartment(1L, "A101")));

        mockMvc.perform(delete(BASE + "/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        verify(apartmentRepository).delete(any(Apartment.class));
    }

    @Test
    void delete_daCoLichSuCuTru_tra409() throws Exception {
        Apartment apartment = apartment(1L, "A101");
        apartment.getResidents().add(Residencies.builder()
                .apartment(apartment)
                .relationshipWithHead("CHỦ HỘ")
                .residenceStatus(ResidenceStatus.MOVED_OUT)
                .validFrom(LocalDate.of(2026, 1, 1))
                .validTo(LocalDate.of(2026, 6, 1))
                .build());
        when(apartmentRepository.findById(1L)).thenReturn(Optional.of(apartment));

        mockMvc.perform(delete(BASE + "/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CONFLICT"))
                .andExpect(jsonPath("$.message")
                        .value("Không thể xóa căn hộ đã có lịch sử cư trú, sở hữu hoặc đóng góp"));
        verify(apartmentRepository, never()).delete(any(Apartment.class));
    }
}

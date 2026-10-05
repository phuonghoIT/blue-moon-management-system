package com.example.demo.dto;

import com.example.demo.entity.ApartmentStatus;
import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApartmentResponseDTO {
    private Long id;
    private String roomNumber;
    private Integer floor;
    private Double area;
    private String roomType;
    private ApartmentStatus status;
    private Integer totalResidents; // Tiện ích: Đếm số người trong phòng mà không cần trả cả mảng residents
    private LocalDateTime createdAt;
}
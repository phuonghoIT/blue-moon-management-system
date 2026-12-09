package com.example.demo.dto;

import com.example.demo.entity.ApartmentRoomType;
import com.example.demo.entity.ApartmentStatus;
import lombok.*;

import java.math.BigDecimal;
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
    private BigDecimal areaM2;
    private ApartmentRoomType roomType;
    private ApartmentStatus status;
    private LocalDateTime createdAt;
}
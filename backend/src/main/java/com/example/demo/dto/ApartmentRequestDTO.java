package com.example.demo.dto;

import com.example.demo.entity.ApartmentRoomType;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApartmentRequestDTO {
    private String roomNumber;
    private Integer floor;
    private BigDecimal areaM2;
    private ApartmentRoomType roomType;
}
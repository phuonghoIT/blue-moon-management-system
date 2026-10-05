package com.example.demo.dto;

import com.example.demo.entity.ApartmentRoomType;
import com.example.demo.entity.ApartmentStatus;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApartmentRequestDTO {
    private String roomNumber;
    private Integer floor;
    private Double area;
    private ApartmentRoomType roomType;
    private ApartmentStatus status; // OCCUPIED hoặc EMPTY
}
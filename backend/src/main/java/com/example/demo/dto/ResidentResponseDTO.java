package com.example.demo.dto;

import com.example.demo.entity.Gender;
import com.example.demo.entity.ResidenceStatus;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResidentResponseDTO {
    private Long id;
    private Long apartmentId;
    private String roomNumber; // Tiện ích: trả về thẳng số phòng (vd: "101") để frontend hiển thị lên bảng luôn
    private String fullName;
    private String nationalId;
    private LocalDate dateOfBirth;
    private Gender gender;
    private String phoneNumber;
    private String relationshipWithHead;
    private Boolean isHouseholdHead;
    private ResidenceStatus residenceStatus;
    private LocalDateTime createdAt;
}

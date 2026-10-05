package com.example.demo.dto;

import com.example.demo.entity.Gender;
import com.example.demo.entity.ResidenceStatus;
import lombok.*;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResidentRequestDTO {
    private Long apartmentId; // ID căn hộ cư dân thuộc về
    private String fullName;
    private String nationalId; // Số CCCD
    private LocalDate dateOfBirth;
    private Gender gender; // MALE, FEMALE, OTHER
    private String phoneNumber;
    private String relationshipWithHead; // "CHỦ HỘ", "VỢ", "CON", ...
    private Boolean isHouseholdHead;
    private ResidenceStatus residenceStatus; // PERMANENT, TEMPORARY, ABSENT
}
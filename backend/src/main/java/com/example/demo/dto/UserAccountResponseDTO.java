package com.example.demo.dto;

import com.example.demo.entity.UserRole;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UserAccountResponseDTO {
    private Long userId;
    private String username;
    private UserRole role;
    private Long personId;
    private Boolean active;
}
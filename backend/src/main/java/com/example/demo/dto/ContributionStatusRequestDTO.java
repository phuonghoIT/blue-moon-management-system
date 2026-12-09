package com.example.demo.dto;

import com.example.demo.entity.ContributionStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ContributionStatusRequestDTO {

    @NotNull
    private ContributionStatus status;
}
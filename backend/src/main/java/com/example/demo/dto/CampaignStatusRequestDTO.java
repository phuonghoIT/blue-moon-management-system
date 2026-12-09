package com.example.demo.dto;

import com.example.demo.entity.CampaignStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CampaignStatusRequestDTO {

    @NotNull
    private CampaignStatus status;
}
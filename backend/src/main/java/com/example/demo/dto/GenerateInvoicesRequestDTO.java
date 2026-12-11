package com.example.demo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GenerateInvoicesRequestDTO {

    @NotNull(message = "Năm thu phí không được để trống")
    @Min(value = 2000, message = "Năm thu phí phải từ 2000 trở lên")
    @Max(value = 2100, message = "Năm thu phí không vượt quá 2100")
    private Integer billingYear;

    @NotNull(message = "Tháng thu phí không được để trống")
    @Min(value = 1, message = "Tháng thu phí phải từ 1 đến 12")
    @Max(value = 12, message = "Tháng thu phí phải từ 1 đến 12")
    private Integer billingMonth;
}

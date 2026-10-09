package com.example.demo.dto;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class FeeConfigRequestDTO {
    @NotNull(message = "Thiếu trường hoặc giá trị null")
    @Min(value = 2500, message = "Phí dịch vụ phải nằm trong khoảng từ 2.500 đến 16.500 VNĐ/m²")
    @Max(value = 16500, message = "Phí dịch vụ phải nằm trong khoảng từ 2.500 đến 16.500 VNĐ/m²")
    private Integer serviceFee;

    @NotNull(message = "Thiếu trường hoặc giá trị null")
    @Min(value = 7000, message = "Phí quản lý phải lớn hơn hoặc bằng 7.000 VNĐ/m²")
    private Integer managementFee;

    // Getters & Setters
    public Integer getServiceFee() { return serviceFee; }
    public void setServiceFee(Integer serviceFee) { this.serviceFee = serviceFee; }
    public Integer getManagementFee() { return managementFee; }
    public void setManagementFee(Integer managementFee) { this.managementFee = managementFee; }
}
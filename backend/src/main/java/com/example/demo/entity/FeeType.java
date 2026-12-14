package com.example.demo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Danh mục khoản thu bắt buộc (bảng fee_types).
 * PBI-03 dùng 2 loại: phí dịch vụ và phí quản lý.
 */
@Entity
@Table(name = "fee_types")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FeeType {

    // ASSUMPTION: mã loại phí chưa được team chốt; module hóa đơn sẽ tham chiếu theo các mã này.
    public static final String CODE_SERVICE_FEE = "SERVICE_FEE";
    public static final String CODE_MANAGEMENT_FEE = "MANAGEMENT_FEE";
    public static final String CODE_PARKING_MOTORCYCLE = "PARKING_MOTORCYCLE";
    public static final String CODE_PARKING_CAR = "PARKING_CAR";
    public static final String CODE_ELECTRICITY = "ELECTRICITY";
    public static final String CODE_WATER = "WATER";
    public static final String CODE_INTERNET = "INTERNET";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ASSUMPTION: schema không ghi độ dài cột, chọn 50 / 100 / 255.
    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "description", length = 255)
    private String description;

    @Builder.Default
    @Column(name = "active", nullable = false)
    private boolean active = true;
}

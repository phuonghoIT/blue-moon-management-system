package com.example.demo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Lịch sử đơn giá theo m2 của từng loại phí (bảng fee_rates).
 *
 * Mỗi dòng có khoảng hiệu lực [effectiveFrom, effectiveTo]; effectiveTo = null nghĩa là
 * khoảng đang mở. Các khoảng của cùng một loại phí không được chồng lấn (được bảo vệ ở DB
 * bằng index/exclusion constraint trong script SQL, không phải ở entity này).
 */
@Entity
@Table(name = "fee_rates")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FeeRate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fee_type_id", nullable = false)
    private FeeType feeType;

    // Tiền và đơn giá dùng NUMERIC(14,2), không dùng số thực dấu phẩy động.
    @Column(name = "rate_per_m2", nullable = false, precision = 14, scale = 2)
    private BigDecimal ratePerM2;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    // null = khoảng đang mở (chưa có ngày kết thúc).
    @Column(name = "effective_to")
    private LocalDate effectiveTo;
}

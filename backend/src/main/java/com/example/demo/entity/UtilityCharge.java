package com.example.demo.entity;

import com.example.demo.config.TimeConfig;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "utility_charges",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_utility_charges_apartment_period",
                columnNames = {"apartment_id", "billing_year", "billing_month"}),
        indexes = @Index(name = "idx_utility_charges_period", columnList = "billing_year, billing_month"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UtilityCharge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "apartment_id", nullable = false)
    private Apartment apartment;

    @Column(name = "billing_year", nullable = false)
    private Integer billingYear;

    @Column(name = "billing_month", nullable = false)
    private Integer billingMonth;

    @Builder.Default
    @Column(name = "electricity_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal electricityAmount = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "water_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal waterAmount = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "internet_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal internetAmount = BigDecimal.ZERO;

    @Column(name = "provider_reference", length = 200)
    private String providerReference;

    @Column(name = "recorded_by_user_id")
    private Long recordedByUserId;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (electricityAmount == null) electricityAmount = BigDecimal.ZERO;
        if (waterAmount == null) waterAmount = BigDecimal.ZERO;
        if (internetAmount == null) internetAmount = BigDecimal.ZERO;
        if (updatedAt == null) updatedAt = OffsetDateTime.now(TimeConfig.ZONE);
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = OffsetDateTime.now(TimeConfig.ZONE);
    }
}

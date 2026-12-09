package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "residencies", indexes = {
    @Index(name = "idx_residencies_person_valid_to", columnList = "person_id, valid_to"),
    @Index(name = "idx_residencies_apartment_status", columnList = "apartment_id, residence_status, valid_to")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Residencies {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "person_id", nullable = false)
    private People person;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "apartment_id", nullable = false)
    private Apartment apartment;

    @Column(name = "relationship_with_head", nullable = false, length = 50)
    private String relationshipWithHead;

    @Column(name = "is_household_head", nullable = false)
    @Builder.Default
    private Boolean isHouseholdHead = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "residence_status", length = 30, nullable = false)
    @Builder.Default
    private ResidenceStatus residenceStatus = ResidenceStatus.PERMANENT;

    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;

    @Column(name = "valid_to")
    private LocalDate validTo;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Transient
    public boolean isCurrent() {
        return validTo == null && residenceStatus != ResidenceStatus.MOVED_OUT;
    }

    @PrePersist
    protected void onCreate() {
        if (validFrom == null) {
            validFrom = LocalDate.now();
        }
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
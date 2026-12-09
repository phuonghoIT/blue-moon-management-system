package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "apartments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Apartment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_number", nullable = false, unique = true, length = 20)
    private String roomNumber;

    @Column(nullable = false)
    private Integer floor;

    @Column(name = "area_m2", nullable = false, precision = 10, scale = 2)
    private BigDecimal areaM2;

    @Enumerated(EnumType.STRING)
    @Column(name = "room_type", length = 50)
    @Builder.Default
    private ApartmentRoomType roomType = ApartmentRoomType.RESIDENTIAL;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "apartment", fetch = FetchType.LAZY)
    @Builder.Default
    private List<Residencies> residents = new ArrayList<>();

    @OneToMany(mappedBy = "apartment", fetch = FetchType.LAZY)
    @Builder.Default
    private List<ApartmentOwnership> ownershipHistory = new ArrayList<>();

    @OneToMany(mappedBy = "apartment", fetch = FetchType.LAZY)
    @Builder.Default
    private List<Contribution> contributions = new ArrayList<>();

    @Transient
    public ApartmentStatus getStatus() {
        return residents.stream().anyMatch(Residencies::isCurrent)
                ? ApartmentStatus.OCCUPIED
                : ApartmentStatus.EMPTY;
    }

    @Transient
    public People getCurrentOwner() {
        return ownershipHistory.stream()
                .filter(ownership -> ownership.getValidTo() == null)
                .map(ApartmentOwnership::getPerson)
                .findFirst()
                .orElse(null);
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
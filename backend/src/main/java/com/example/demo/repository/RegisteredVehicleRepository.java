package com.example.demo.repository;

import com.example.demo.entity.RegisteredVehicle;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RegisteredVehicleRepository extends JpaRepository<RegisteredVehicle, Long> {

    @EntityGraph(attributePaths = "apartment")
    List<RegisteredVehicle> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = "apartment")
    List<RegisteredVehicle> findByApartment_IdOrderByValidToAscPlateNumberAsc(Long apartmentId);

    @Query("""
            select v from RegisteredVehicle v
            join fetch v.apartment
            where v.validFrom <= :periodEnd
              and (v.validTo is null or v.validTo >= :periodStart)
            """)
    List<RegisteredVehicle> findOverlappingPeriod(@Param("periodStart") LocalDate periodStart,
                                                  @Param("periodEnd") LocalDate periodEnd);

    boolean existsByPlateNumberIgnoreCaseAndValidToIsNull(String plateNumber);

    Optional<RegisteredVehicle> findByIdAndValidToIsNull(Long id);
}

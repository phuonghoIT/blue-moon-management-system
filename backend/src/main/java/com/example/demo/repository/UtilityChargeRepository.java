package com.example.demo.repository;

import com.example.demo.entity.UtilityCharge;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UtilityChargeRepository extends JpaRepository<UtilityCharge, Long> {

    Optional<UtilityCharge> findByApartment_IdAndBillingYearAndBillingMonth(
            Long apartmentId, Integer billingYear, Integer billingMonth);

    @EntityGraph(attributePaths = "apartment")
    List<UtilityCharge> findByBillingYearAndBillingMonthOrderByApartment_RoomNumberAsc(
            Integer billingYear, Integer billingMonth);
}

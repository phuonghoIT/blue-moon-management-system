package com.bluemoon.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.bluemoon.entity.Resident;

@Repository
public interface ResidentRepository extends JpaRepository<Resident, Long> {
    List<Resident> findByApartment_Id(Long apartmentId);
    boolean existsByApartment_Id(Long apartmentId);
    boolean existsByNationalId(String nationalId);
    boolean existsByApartment_IdAndIsHouseholdHeadTrue(Long apartmentId);
}

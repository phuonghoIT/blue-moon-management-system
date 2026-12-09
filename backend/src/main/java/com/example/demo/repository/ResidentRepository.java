package com.example.demo.repository;

import com.example.demo.entity.ResidenceStatus;
import com.example.demo.entity.Resident;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ResidentRepository extends JpaRepository<Resident, Long> {
    List<Resident> findByApartment_IdAndValidToIsNullAndResidenceStatusNot(
        Long apartmentId, ResidenceStatus status);

    List<Resident> findByValidToIsNullAndResidenceStatusNot(ResidenceStatus status);

    Optional<Resident> findByIdAndValidToIsNullAndResidenceStatusNot(
        Long id, ResidenceStatus status);

    boolean existsByPerson_IdAndValidToIsNullAndResidenceStatusNot(
        Long personId, ResidenceStatus status);

    boolean existsByApartment_IdAndIsHouseholdHeadTrueAndValidToIsNullAndResidenceStatusNot(
        Long apartmentId, ResidenceStatus status);

}
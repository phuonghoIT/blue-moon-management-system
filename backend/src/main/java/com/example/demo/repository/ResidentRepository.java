package com.example.demo.repository;

import com.example.demo.entity.ResidenceStatus;
import com.example.demo.entity.Residencies;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ResidentRepository extends JpaRepository<Residencies, Long> {
    List<Residencies> findByApartment_IdAndValidToIsNullAndResidenceStatusNot(
        Long apartmentId, ResidenceStatus status);

    List<Residencies> findByValidToIsNullAndResidenceStatusNot(ResidenceStatus status);

    List<Residencies> findByPerson_IdAndValidToIsNullAndResidenceStatusNot(
        Long personId, ResidenceStatus status);

    Optional<Residencies> findByIdAndValidToIsNullAndResidenceStatusNot(
        Long id, ResidenceStatus status);

    boolean existsByPerson_IdAndValidToIsNullAndResidenceStatusNot(
        Long personId, ResidenceStatus status);

    boolean existsByApartment_IdAndIsHouseholdHeadTrueAndValidToIsNullAndResidenceStatusNot(
        Long apartmentId, ResidenceStatus status);

}
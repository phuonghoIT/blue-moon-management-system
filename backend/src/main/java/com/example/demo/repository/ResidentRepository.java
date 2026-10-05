package com.example.demo.repository;

import com.example.demo.entity.ResidenceStatus;
import com.example.demo.entity.Resident;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ResidentRepository extends JpaRepository<Resident, Long> {
    List<Resident> findByApartmentId(Long apartmentId);
    Optional<Resident> findByNationalId(String nationalId);
    List<Resident> findByResidenceStatus(String residenceStatus);
    List<Resident> findByResidenceStatusNot(ResidenceStatus status);
    List<Resident> findByApartmentIdAndResidenceStatusNot(Long apartmentId, ResidenceStatus status);

}
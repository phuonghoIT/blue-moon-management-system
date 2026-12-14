package com.example.demo.repository;

import com.example.demo.entity.ApartmentOwnership;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApartmentOwnershipRepository extends JpaRepository<ApartmentOwnership, Long> {

    @EntityGraph(attributePaths = {"person", "apartment"})
    List<ApartmentOwnership> findAllByOrderByValidFromDesc();

    @EntityGraph(attributePaths = {"person", "apartment"})
    List<ApartmentOwnership> findByApartment_IdOrderByValidFromDesc(Long apartmentId);

    @EntityGraph(attributePaths = {"person", "apartment"})
    List<ApartmentOwnership> findByPerson_IdOrderByValidFromDesc(Long personId);

    @EntityGraph(attributePaths = {"person", "apartment"})
    List<ApartmentOwnership> findByApartment_IdAndPerson_IdOrderByValidFromDesc(
            Long apartmentId, Long personId);

    @EntityGraph(attributePaths = {"person", "apartment"})
    Optional<ApartmentOwnership> findById(Long id);

    Optional<ApartmentOwnership> findByApartment_IdAndValidToIsNull(Long apartmentId);
}

package com.example.demo.repository;

import com.example.demo.entity.ApartmentOwnership;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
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

    @Query("""
            select o from ApartmentOwnership o
            join fetch o.apartment a
            join fetch o.person p
            where p.id = :personId
              and o.validFrom <= :onDate
              and (o.validTo is null or o.validTo >= :onDate)
            """)
    List<ApartmentOwnership> findOwnedByPersonOn(
            @Param("personId") Long personId, @Param("onDate") LocalDate onDate);

    @Query("""
            select o from ApartmentOwnership o
            join fetch o.apartment a
            join fetch o.person p
            where o.validFrom <= :billingDate
              and (o.validTo is null or o.validTo >= :billingDate)
              and a.areaM2 > 0
            """)
    List<ApartmentOwnership> findBillableOwnersAt(@Param("billingDate") LocalDate billingDate);
}

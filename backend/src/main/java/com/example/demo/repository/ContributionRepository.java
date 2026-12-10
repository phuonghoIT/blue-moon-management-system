package com.example.demo.repository;

import com.example.demo.entity.Contribution;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ContributionRepository extends JpaRepository<Contribution, Long> {
    List<Contribution> findAllByOrderByCreatedAtDesc();

    List<Contribution> findByCampaign_IdOrderByCreatedAtDesc(Long campaignId);

    List<Contribution> findByApartment_IdOrderByCreatedAtDesc(Long apartmentId);

    List<Contribution> findByApartment_IdInOrderByCreatedAtDesc(List<Long> apartmentIds);

    List<Contribution> findByCampaign_IdAndApartment_IdOrderByCreatedAtDesc(
            Long campaignId, Long apartmentId);
}

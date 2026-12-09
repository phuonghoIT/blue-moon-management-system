package com.example.demo.repository;

import com.example.demo.entity.Contribution;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ContributionRepository extends JpaRepository<Contribution, Long> {
    List<Contribution> findByCampaign_Id(Long campaignId);

    List<Contribution> findByApartment_Id(Long apartmentId);

    List<Contribution> findByCampaign_IdAndApartment_Id(Long campaignId, Long apartmentId);
}

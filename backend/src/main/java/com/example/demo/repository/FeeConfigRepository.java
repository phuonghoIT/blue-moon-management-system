package com.example.demo.repository;

import com.example.entity.FeeConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDateTime;
import java.util.Optional;

public interface FeeConfigRepository extends JpaRepository<FeeConfig, Long> {
    Optional<FeeConfig> findFirstByAppliedFromLessThanEqualOrderByAppliedFromDescCreatedAtDescIdDesc(LocalDateTime now);

    Optional<FeeConfig> findFirstByOrderByIdDesc();

    @Query(value = "SELECT 1 FROM pg_advisory_xact_lock(hashtext('cau_hinh_bieu_phi'))", nativeQuery = true)
    Integer lockForWrite();
}
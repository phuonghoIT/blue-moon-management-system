package com.example.demo.repository;

import com.example.demo.entity.FeeType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface FeeTypeRepository extends JpaRepository<FeeType, Long> {

    Optional<FeeType> findByCode(String code);

    List<FeeType> findByCodeIn(Collection<String> codes);
}

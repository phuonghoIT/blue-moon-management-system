package com.example.demo.repository;

import com.example.demo.entity.Apartment;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ApartmentRepository extends JpaRepository<Apartment, Long> {
    Optional<Apartment> findByRoomNumber(String roomNumber);
    boolean existsByRoomNumber(String roomNumber);
    boolean existsByRoomNumberAndIdNot(String roomNumber, Long id);

    /**
     * Nạp kèm danh sách cư trú trong cùng một query: trạng thái căn hộ (getStatus) được suy ra
     * từ cư trú, nên nếu để lazy thì mỗi căn hộ trong danh sách sẽ tốn thêm một query (N+1).
     */
    @Override
    @EntityGraph(attributePaths = "residents")
    List<Apartment> findAll(Sort sort);
}

package com.example.demo.repository;

import com.example.demo.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    /**
     * Lấy nhật ký theo loại đối tượng, phân trang (dùng cho GET /history).
     * Sắp xếp do phía gọi truyền qua Pageable, ví dụ Sort.by(DESC, "createdAt", "id").
     */
    Page<AuditLog> findByEntityType(String entityType, Pageable pageable);
}

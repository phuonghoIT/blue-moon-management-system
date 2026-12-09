package com.example.demo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Map;

/**
 * Nhật ký thay đổi dùng chung cho các module (bảng audit_logs).
 * Không ghi mật khẩu, JWT hay thông tin bí mật vào oldValues / newValues.
 */
@Entity
@Table(name = "audit_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    public static final String ACTION_CREATE = "CREATE";
    public static final String ACTION_UPDATE = "UPDATE";
    public static final String ACTION_DELETE = "DELETE";

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // FK -> app_users.id; null nếu là thao tác hệ thống.
    // Để kiểu Long vì chưa có entity AppUser; thêm ràng buộc FK khi bảng app_users được tạo.
    @Column(name = "actor_user_id")
    private Long actorUserId;

    // ASSUMPTION: schema không ghi độ dài cột, chọn 50 cho entity_type và 30 cho action.
    @Column(name = "entity_type", nullable = false, length = 50)
    private String entityType;

    // Cho phép null để dùng được cả khi một dòng log mô tả nhiều đối tượng.
    @Column(name = "entity_id")
    private Long entityId;

    @Column(name = "action", nullable = false, length = 30)
    private String action;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "old_values", columnDefinition = "jsonb")
    private Map<String, Object> oldValues;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "new_values", columnDefinition = "jsonb")
    private Map<String, Object> newValues;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    // Dự phòng. Service nên tự gán createdAt từ một mốc thời gian dùng chung trong transaction.
    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now(ZONE);
        }
    }
}

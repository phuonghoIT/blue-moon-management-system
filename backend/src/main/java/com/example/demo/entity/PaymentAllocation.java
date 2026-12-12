package com.example.demo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;

import java.math.BigDecimal;

/**
 * Chi tiết phân bổ số tiền của một biên lai vào từng hóa đơn định kỳ hoặc khoản đóng góp tự nguyện.
 * Ràng buộc XOR: mỗi dòng chỉ được tham chiếu đúng một trong invoice_id hoặc contribution_id.
 */
@Entity
@Table(
        name = "payment_allocations",
        indexes = {
                @Index(name = "idx_payment_allocations_payment", columnList = "payment_id"),
                @Index(name = "idx_payment_allocations_invoice", columnList = "invoice_id"),
                @Index(name = "idx_payment_allocations_contribution", columnList = "contribution_id")
        }
)
@Check(constraints = "(invoice_id IS NOT NULL AND contribution_id IS NULL) OR (invoice_id IS NULL AND contribution_id IS NOT NULL)")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_id", nullable = false)
    private Payment payment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invoice_id")
    private Invoice invoice;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contribution_id")
    private Contribution contribution;

    @Column(name = "amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;
}

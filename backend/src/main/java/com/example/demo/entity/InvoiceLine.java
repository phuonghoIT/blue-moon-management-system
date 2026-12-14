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
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Chi tiết từng khoản phí trên hóa đơn (bảng invoice_lines).
 * Giá trị diện tích và đơn giá được đóng băng (snapshot) tại thời điểm lập bảng kê.
 */
@Entity
@Table(
        name = "invoice_lines",
        indexes = @Index(name = "idx_invoice_lines_invoice_id", columnList = "invoice_id")
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvoiceLine {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "invoice_lines_seq_gen")
    @SequenceGenerator(name = "invoice_lines_seq_gen", sequenceName = "invoice_lines_seq", allocationSize = 50)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fee_type_id", nullable = false)
    private FeeType feeType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fee_rate_id")
    private FeeRate feeRate;

    @Column(name = "area_snapshot", precision = 10, scale = 2)
    private BigDecimal areaSnapshot;

    @Column(name = "quantity_snapshot", precision = 14, scale = 2)
    private BigDecimal quantitySnapshot;

    @Column(name = "unit_label_snapshot", length = 30)
    private String unitLabelSnapshot;

    @Column(name = "description_snapshot", length = 200)
    private String descriptionSnapshot;

    @Column(name = "source_reference_snapshot", length = 100)
    private String sourceReferenceSnapshot;

    @Column(name = "unit_price_snapshot", nullable = false, precision = 14, scale = 2)
    private BigDecimal unitPriceSnapshot;

    @Column(name = "amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;
}

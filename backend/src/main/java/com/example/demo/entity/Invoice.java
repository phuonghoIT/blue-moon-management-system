package com.example.demo.entity;

import com.example.demo.config.TimeConfig;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Hóa đơn thu phí định kỳ hàng tháng theo căn hộ (bảng invoices).
 */
@Entity
@Table(
        name = "invoices",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_invoices_apartment_period_adjustment",
                columnNames = {"apartment_id", "billing_year", "billing_month", "adjustment_sequence"}
        ),
        indexes = {
                @Index(name = "idx_invoices_period", columnList = "billing_year, billing_month"),
                @Index(name = "idx_invoices_adjustment_of", columnList = "adjustment_of_invoice_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "invoices_seq_gen")
    @SequenceGenerator(name = "invoices_seq_gen", sequenceName = "invoices_seq", allocationSize = 50)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "apartment_id", nullable = false)
    private Apartment apartment;

    @Column(name = "billing_year", nullable = false)
    private Integer billingYear;

    @Column(name = "billing_month", nullable = false)
    private Integer billingMonth;

    @Column(name = "billed_to_person_id")
    private Long billedToPersonId;

    @Column(name = "billed_to_name_snapshot", length = 100)
    private String billedToNameSnapshot;

    @Builder.Default
    @Column(name = "adjustment_sequence", nullable = false, columnDefinition = "integer default 0")
    private Integer adjustmentSequence = 0;

    @Column(name = "adjustment_of_invoice_id")
    private Long adjustmentOfInvoiceId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.PERSIST, fetch = FetchType.LAZY)
    @Builder.Default
    private List<InvoiceLine> lines = new ArrayList<>();

    public void addLine(InvoiceLine line) {
        if (line != null) {
            line.setInvoice(this);
            lines.add(line);
        }
    }

    @PrePersist
    protected void onCreate() {
        if (adjustmentSequence == null) {
            adjustmentSequence = 0;
        }
        if (createdAt == null) {
            createdAt = OffsetDateTime.now(TimeConfig.ZONE);
        }
    }
}

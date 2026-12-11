package com.example.demo.repository;

import com.example.demo.entity.PaymentAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

@Repository
public interface PaymentAllocationRepository extends JpaRepository<PaymentAllocation, Long> {

    interface AllocationSumProjection {
        Long getTargetId();

        BigDecimal getTotalPaid();
    }

    /**
     * Tính tổng tiền đã thu (chỉ tính giao dịch CONFIRMED) theo danh sách invoiceIds trong 1 query.
     */
    @Query("""
            select pa.invoice.id as targetId, coalesce(sum(pa.amount), 0) as totalPaid
            from PaymentAllocation pa
            where pa.invoice.id in :invoiceIds
              and pa.payment.status = com.example.demo.entity.PaymentStatus.CONFIRMED
            group by pa.invoice.id
            """)
    List<AllocationSumProjection> sumConfirmedPaidByInvoiceIds(@Param("invoiceIds") Collection<Long> invoiceIds);

    /**
     * Tính tổng tiền đã thu (chỉ tính giao dịch CONFIRMED) theo danh sách contributionIds trong 1 query.
     */
    @Query("""
            select pa.contribution.id as targetId, coalesce(sum(pa.amount), 0) as totalPaid
            from PaymentAllocation pa
            where pa.contribution.id in :contributionIds
              and pa.payment.status = com.example.demo.entity.PaymentStatus.CONFIRMED
            group by pa.contribution.id
            """)
    List<AllocationSumProjection> sumConfirmedPaidByContributionIds(
            @Param("contributionIds") Collection<Long> contributionIds);
}

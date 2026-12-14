package com.example.demo.repository;

import com.example.demo.entity.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

                @Query("""
                                                select coalesce(sum(p.totalAmount), 0) from Payment p
                                                where p.status = com.example.demo.entity.PaymentStatus.CONFIRMED
                                                        and p.paidAt >= :fromPaidAt and p.paidAt < :toPaidAtExclusive
                                                """)
                BigDecimal sumConfirmedAmountBetween(@Param("fromPaidAt") OffsetDateTime fromPaidAt,
                                                                                                                                                                 @Param("toPaidAtExclusive") OffsetDateTime toPaidAtExclusive);

                @Query("""
                                                select count(p) from Payment p
                                                where p.status = com.example.demo.entity.PaymentStatus.CONFIRMED
                                                        and p.paidAt >= :fromPaidAt and p.paidAt < :toPaidAtExclusive
                                                """)
                long countConfirmedBetween(@Param("fromPaidAt") OffsetDateTime fromPaidAt,
                                                                                                                         @Param("toPaidAtExclusive") OffsetDateTime toPaidAtExclusive);

    /**
     * Khóa advisory theo transaction cho từng căn hộ khi ghi nhận thanh toán,
     * chặn tình trạng thu trùng hoặc thu vượt công nợ khi nhiều thủ quỹ thao tác đồng thời.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    @Query(
            value = "select 1 from pg_advisory_xact_lock("
                    + "hashtextextended('payments:' || cast(:apartmentId as text), 0::bigint))",
            nativeQuery = true
    )
    Integer lockForApartment(@Param("apartmentId") Long apartmentId);

    @Transactional(propagation = Propagation.MANDATORY)
    @Modifying
    @Query(
            value = "create sequence if not exists payment_receipt_seq start with 1 increment by 1",
            nativeQuery = true
    )
    void ensureReceiptSequenceExists();

    @Transactional(propagation = Propagation.MANDATORY)
    @Query(value = "select nextval('payment_receipt_seq')", nativeQuery = true)
    Long nextReceiptSequence();

    /**
     * Truy vấn danh sách biên lai có phân trang (chỉ fetch @ManyToOne để tránh phân trang trong RAM).
     * Service cần truyền mốc thời gian non-null để tận dụng index và tránh lỗi suy kiểu null của PostgreSQL.
     */
    @EntityGraph(attributePaths = {"apartment", "receivedBy", "receivedBy.person"})
    @Query("""
            select p from Payment p
            where (:apartmentId is null or p.apartment.id = :apartmentId)
              and p.paidAt >= :fromPaidAt
              and p.paidAt < :toPaidAtExclusive
            order by p.paidAt desc, p.id desc
            """)
    Page<Payment> findFiltered(@Param("apartmentId") Long apartmentId,
                               @Param("fromPaidAt") OffsetDateTime fromPaidAt,
                               @Param("toPaidAtExclusive") OffsetDateTime toPaidAtExclusive,
                               Pageable pageable);

    @EntityGraph(attributePaths = {"apartment", "receivedBy", "receivedBy.person"})
    @Query("""
            select p from Payment p
            where p.apartment.id in :apartmentIds
              and p.paidAt >= :fromPaidAt
              and p.paidAt < :toPaidAtExclusive
            order by p.paidAt desc, p.id desc
            """)
    Page<Payment> findMineFiltered(@Param("apartmentIds") Collection<Long> apartmentIds,
                                   @Param("fromPaidAt") OffsetDateTime fromPaidAt,
                                   @Param("toPaidAtExclusive") OffsetDateTime toPaidAtExclusive,
                                   Pageable pageable);

    @EntityGraph(attributePaths = {"apartment", "receivedBy", "receivedBy.person"})
    @Query("""
            select distinct p from Payment p
            where p.paidAt >= :fromPaidAt
              and p.paidAt < :toPaidAtExclusive
              and (
                  p.apartment.id in :apartmentIds
                  or exists (
                      select pa.id from PaymentAllocation pa
                      where pa.payment = p and pa.invoice.billedToPersonId = :personId
                  )
              )
            order by p.paidAt desc, p.id desc
            """)
    Page<Payment> findMineForPersonFiltered(@Param("personId") Long personId,
                                            @Param("apartmentIds") Collection<Long> apartmentIds,
                                            @Param("fromPaidAt") OffsetDateTime fromPaidAt,
                                            @Param("toPaidAtExclusive") OffsetDateTime toPaidAtExclusive,
                                            Pageable pageable);

    @EntityGraph(attributePaths = {
            "apartment",
            "receivedBy",
            "receivedBy.person",
            "allocations",
            "allocations.invoice",
            "allocations.contribution",
            "allocations.contribution.campaign"
    })
    @Query("select p from Payment p where p.id = :id")
    Optional<Payment> findDetailById(@Param("id") Long id);
}

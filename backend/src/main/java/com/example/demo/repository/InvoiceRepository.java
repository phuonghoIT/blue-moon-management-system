package com.example.demo.repository;

import com.example.demo.entity.Invoice;
import com.example.demo.entity.InvoiceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    /**
     * Khóa advisory theo transaction cho từng kỳ thu (billingYear, billingMonth),
     * tránh xung đột namespace với các module khác và chống lập trùng bảng kê khi gọi đồng thời.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    @Query(
            value = "select 1 from pg_advisory_xact_lock(hashtext('invoices'), :year * 100 + :month)",
            nativeQuery = true
    )
    Integer lockForBillingPeriod(@Param("year") int year, @Param("month") int month);

    boolean existsByBillingYearAndBillingMonthAndAdjustmentSequence(
            Integer billingYear, Integer billingMonth, Integer adjustmentSequence);

    @EntityGraph(attributePaths = {"apartment", "lines", "lines.feeType"})
    Optional<Invoice> findByApartment_IdAndBillingYearAndBillingMonthAndAdjustmentSequence(
            Long apartmentId, Integer billingYear, Integer billingMonth, Integer adjustmentSequence);

    @EntityGraph(attributePaths = {"apartment", "lines", "lines.feeType"})
    List<Invoice> findByApartment_IdAndBillingYearAndBillingMonthAndAdjustmentSequenceGreaterThanOrderByAdjustmentSequenceDesc(
            Long apartmentId, Integer billingYear, Integer billingMonth, Integer adjustmentSequence);

    @EntityGraph(attributePaths = {"apartment", "lines", "lines.feeType"})
    List<Invoice> findByApartment_IdAndBillingYearAndBillingMonthOrderByAdjustmentSequenceAsc(
            Long apartmentId, Integer billingYear, Integer billingMonth);

    @Query("""
            select coalesce(max(i.adjustmentSequence), 0) from Invoice i
            where i.apartment.id = :apartmentId
              and i.billingYear = :year
              and i.billingMonth = :month
            """)
    Integer findMaxAdjustmentSequence(@Param("apartmentId") Long apartmentId,
                                      @Param("year") Integer year,
                                      @Param("month") Integer month);

    @EntityGraph(attributePaths = "apartment")
    @Query("""
            select i from Invoice i
            where (i.billedToPersonId = :personId or i.apartment.id in :residentApartmentIds)
              and (:year is null or i.billingYear = :year)
              and (:month is null or i.billingMonth = :month)
              and (:filterStatus = false
                   or (:unpaidOnly = true and
                       coalesce((select sum(pa.amount) from PaymentAllocation pa
                                 where pa.invoice = i and pa.payment.status =
                                        com.example.demo.entity.PaymentStatus.CONFIRMED), 0) <= 0)
                   or (:partialOnly = true and
                       coalesce((select sum(pa.amount) from PaymentAllocation pa
                                 where pa.invoice = i and pa.payment.status =
                                        com.example.demo.entity.PaymentStatus.CONFIRMED), 0) > 0 and
                       coalesce((select sum(line.amount) from InvoiceLine line where line.invoice = i), 0) >
                        coalesce((select sum(pa.amount) from PaymentAllocation pa
                                  where pa.invoice = i and pa.payment.status =
                                        com.example.demo.entity.PaymentStatus.CONFIRMED), 0))
                   or (:paidOnly = true and
                       coalesce((select sum(pa.amount) from PaymentAllocation pa
                                 where pa.invoice = i and pa.payment.status =
                                       com.example.demo.entity.PaymentStatus.CONFIRMED), 0) >=
                       coalesce((select sum(line.amount) from InvoiceLine line where line.invoice = i), 0)))
              and (:outstandingOnly = false or
                   coalesce((select sum(pa.amount) from PaymentAllocation pa
                             where pa.invoice = i and pa.payment.status =
                                   com.example.demo.entity.PaymentStatus.CONFIRMED), 0) <
                   coalesce((select sum(line.amount) from InvoiceLine line where line.invoice = i), 0))
            order by i.billingYear desc, i.billingMonth desc, i.apartment.roomNumber asc
            """)
    Page<Invoice> findMineForPerson(@Param("personId") Long personId,
                                    @Param("residentApartmentIds") Collection<Long> residentApartmentIds,
                                    @Param("year") Integer year,
                                    @Param("month") Integer month,
                                    @Param("filterStatus") boolean filterStatus,
                                    @Param("unpaidOnly") boolean unpaidOnly,
                                    @Param("partialOnly") boolean partialOnly,
                                    @Param("paidOnly") boolean paidOnly,
                                    @Param("outstandingOnly") boolean outstandingOnly,
                                    Pageable pageable);

    /**
     * Chỉ fetch quan hệ @ManyToOne (apartment) khi phân trang để tránh Hibernate phân trang trong RAM (HHH90003004).
     * Các dòng InvoiceLine được nạp riêng theo lô qua InvoiceLineRepository.
     */
    @EntityGraph(attributePaths = "apartment")
    @Query("""
            select i from Invoice i
            where (:year is null or i.billingYear = :year)
              and (:month is null or i.billingMonth = :month)
              and (:apartmentId is null or i.apartment.id = :apartmentId)
              and (:outstandingOnly = false or
                   coalesce((select sum(pa.amount) from PaymentAllocation pa
                            where pa.invoice = i and pa.payment.status = com.example.demo.entity.PaymentStatus.CONFIRMED), 0) <
                   coalesce((select sum(line.amount) from InvoiceLine line where line.invoice = i), 0))
            order by i.billingYear desc, i.billingMonth desc, i.apartment.roomNumber asc
            """)
    Page<Invoice> findFilteredNoStatus(@Param("year") Integer year,
                                      @Param("month") Integer month,
                                      @Param("apartmentId") Long apartmentId,
                                      @Param("outstandingOnly") boolean outstandingOnly,
                                      Pageable pageable);

    @EntityGraph(attributePaths = "apartment")
    @Query("""
            select i from Invoice i
            where (:year is null or i.billingYear = :year)
              and (:month is null or i.billingMonth = :month)
              and (:apartmentId is null or i.apartment.id = :apartmentId)
              and coalesce((select sum(pa.amount) from PaymentAllocation pa
                            where pa.invoice = i and pa.payment.status = com.example.demo.entity.PaymentStatus.CONFIRMED), 0) = 0
              and (:outstandingOnly = false or
                   coalesce((select sum(pa.amount) from PaymentAllocation pa
                            where pa.invoice = i and pa.payment.status = com.example.demo.entity.PaymentStatus.CONFIRMED), 0) <
                   coalesce((select sum(line.amount) from InvoiceLine line where line.invoice = i), 0))
            order by i.billingYear desc, i.billingMonth desc, i.apartment.roomNumber asc
            """)
    Page<Invoice> findFilteredUnpaid(@Param("year") Integer year,
                                    @Param("month") Integer month,
                                    @Param("apartmentId") Long apartmentId,
                                    @Param("outstandingOnly") boolean outstandingOnly,
                                    Pageable pageable);

    @EntityGraph(attributePaths = "apartment")
    @Query("""
            select i from Invoice i
            where (:year is null or i.billingYear = :year)
              and (:month is null or i.billingMonth = :month)
              and (:apartmentId is null or i.apartment.id = :apartmentId)
              and coalesce((select sum(pa.amount) from PaymentAllocation pa
                            where pa.invoice = i and pa.payment.status = com.example.demo.entity.PaymentStatus.CONFIRMED), 0) > 0
              and coalesce((select sum(pa.amount) from PaymentAllocation pa
                            where pa.invoice = i and pa.payment.status = com.example.demo.entity.PaymentStatus.CONFIRMED), 0) <
                  coalesce((select sum(line.amount) from InvoiceLine line where line.invoice = i), 0)
            order by i.billingYear desc, i.billingMonth desc, i.apartment.roomNumber asc
            """)
    Page<Invoice> findFilteredPartial(@Param("year") Integer year,
                                     @Param("month") Integer month,
                                     @Param("apartmentId") Long apartmentId,
                                     @Param("outstandingOnly") boolean outstandingOnly,
                                     Pageable pageable);

    @EntityGraph(attributePaths = "apartment")
    @Query("""
            select i from Invoice i
            where (:year is null or i.billingYear = :year)
              and (:month is null or i.billingMonth = :month)
              and (:apartmentId is null or i.apartment.id = :apartmentId)
              and coalesce((select sum(pa.amount) from PaymentAllocation pa
                            where pa.invoice = i and pa.payment.status = com.example.demo.entity.PaymentStatus.CONFIRMED), 0) >=
                  coalesce((select sum(line.amount) from InvoiceLine line where line.invoice = i), 0)
            order by i.billingYear desc, i.billingMonth desc, i.apartment.roomNumber asc
            """)
    Page<Invoice> findFilteredPaid(@Param("year") Integer year,
                                   @Param("month") Integer month,
                                   @Param("apartmentId") Long apartmentId,
                                   Pageable pageable);

    @EntityGraph(attributePaths = "apartment")
    @Query("""
            select i from Invoice i
            where i.apartment.id in :apartmentIds
              and (:year is null or i.billingYear = :year)
              and (:month is null or i.billingMonth = :month)
              and (:outstandingOnly = false or
                   coalesce((select sum(pa.amount) from PaymentAllocation pa
                            where pa.invoice = i and pa.payment.status = com.example.demo.entity.PaymentStatus.CONFIRMED), 0) <
                   coalesce((select sum(line.amount) from InvoiceLine line where line.invoice = i), 0))
            order by i.billingYear desc, i.billingMonth desc, i.apartment.roomNumber asc
            """)
    Page<Invoice> findMineFilteredNoStatus(@Param("apartmentIds") Collection<Long> apartmentIds,
                                          @Param("year") Integer year,
                                          @Param("month") Integer month,
                                          @Param("outstandingOnly") boolean outstandingOnly,
                                          Pageable pageable);

    @EntityGraph(attributePaths = "apartment")
    @Query("""
            select i from Invoice i
            where i.apartment.id in :apartmentIds
              and (:year is null or i.billingYear = :year)
              and (:month is null or i.billingMonth = :month)
              and coalesce((select sum(pa.amount) from PaymentAllocation pa
                            where pa.invoice = i and pa.payment.status = com.example.demo.entity.PaymentStatus.CONFIRMED), 0) = 0
              and (:outstandingOnly = false or
                   coalesce((select sum(pa.amount) from PaymentAllocation pa
                            where pa.invoice = i and pa.payment.status = com.example.demo.entity.PaymentStatus.CONFIRMED), 0) <
                   coalesce((select sum(line.amount) from InvoiceLine line where line.invoice = i), 0))
            order by i.billingYear desc, i.billingMonth desc, i.apartment.roomNumber asc
            """)
    Page<Invoice> findMineFilteredUnpaid(@Param("apartmentIds") Collection<Long> apartmentIds,
                                        @Param("year") Integer year,
                                        @Param("month") Integer month,
                                        @Param("outstandingOnly") boolean outstandingOnly,
                                        Pageable pageable);

    @EntityGraph(attributePaths = "apartment")
    @Query("""
            select i from Invoice i
            where i.apartment.id in :apartmentIds
              and (:year is null or i.billingYear = :year)
              and (:month is null or i.billingMonth = :month)
              and coalesce((select sum(pa.amount) from PaymentAllocation pa
                            where pa.invoice = i and pa.payment.status = com.example.demo.entity.PaymentStatus.CONFIRMED), 0) > 0
              and coalesce((select sum(pa.amount) from PaymentAllocation pa
                            where pa.invoice = i and pa.payment.status = com.example.demo.entity.PaymentStatus.CONFIRMED), 0) <
                  coalesce((select sum(line.amount) from InvoiceLine line where line.invoice = i), 0)
            order by i.billingYear desc, i.billingMonth desc, i.apartment.roomNumber asc
            """)
    Page<Invoice> findMineFilteredPartial(@Param("apartmentIds") Collection<Long> apartmentIds,
                                         @Param("year") Integer year,
                                         @Param("month") Integer month,
                                         @Param("outstandingOnly") boolean outstandingOnly,
                                         Pageable pageable);

    @EntityGraph(attributePaths = "apartment")
    @Query("""
            select i from Invoice i
            where i.apartment.id in :apartmentIds
              and (:year is null or i.billingYear = :year)
              and (:month is null or i.billingMonth = :month)
              and coalesce((select sum(pa.amount) from PaymentAllocation pa
                            where pa.invoice = i and pa.payment.status = com.example.demo.entity.PaymentStatus.CONFIRMED), 0) >=
                  coalesce((select sum(line.amount) from InvoiceLine line where line.invoice = i), 0)
            order by i.billingYear desc, i.billingMonth desc, i.apartment.roomNumber asc
            """)
    Page<Invoice> findMineFilteredPaid(@Param("apartmentIds") Collection<Long> apartmentIds,
                                       @Param("year") Integer year,
                                       @Param("month") Integer month,
                                       Pageable pageable);

    @EntityGraph(attributePaths = {"apartment", "lines", "lines.feeType"})
    @Query("select i from Invoice i where i.id = :id")
    Optional<Invoice> findDetailById(@Param("id") Long id);

    @EntityGraph(attributePaths = "apartment")
    @Query("""
            select i from Invoice i
            where i.apartment.id = :apartmentId
            order by i.billingYear asc, i.billingMonth asc
            """)
    List<Invoice> findByApartmentIdOrderByPeriodAsc(@Param("apartmentId") Long apartmentId);
}

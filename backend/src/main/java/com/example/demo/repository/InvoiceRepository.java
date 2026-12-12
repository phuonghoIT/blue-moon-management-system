package com.example.demo.repository;

import com.example.demo.entity.Invoice;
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

    boolean existsByBillingYearAndBillingMonth(Integer billingYear, Integer billingMonth);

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
            order by i.billingYear desc, i.billingMonth desc, i.apartment.roomNumber asc
            """)
    Page<Invoice> findFiltered(@Param("year") Integer year,
                               @Param("month") Integer month,
                               @Param("apartmentId") Long apartmentId,
                               Pageable pageable);

    @EntityGraph(attributePaths = "apartment")
    @Query("""
            select i from Invoice i
            where i.apartment.id in :apartmentIds
              and (:year is null or i.billingYear = :year)
              and (:month is null or i.billingMonth = :month)
            order by i.billingYear desc, i.billingMonth desc, i.apartment.roomNumber asc
            """)
    Page<Invoice> findMineFiltered(@Param("apartmentIds") Collection<Long> apartmentIds,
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

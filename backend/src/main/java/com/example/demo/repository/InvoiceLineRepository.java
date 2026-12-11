package com.example.demo.repository;

import com.example.demo.entity.InvoiceLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface InvoiceLineRepository extends JpaRepository<InvoiceLine, Long> {

    /**
     * Nạp hàng loạt các dòng phí kèm FeeType cho danh sách invoiceIds trong 1 query duy nhất (tránh N+1).
     */
    @Query("""
            select l from InvoiceLine l
            join fetch l.feeType
            where l.invoice.id in :invoiceIds
            order by l.id asc
            """)
    List<InvoiceLine> findByInvoiceIdsWithFeeType(@Param("invoiceIds") Collection<Long> invoiceIds);
}

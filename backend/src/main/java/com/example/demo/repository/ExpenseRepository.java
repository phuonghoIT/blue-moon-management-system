package com.example.demo.repository;

import com.example.demo.entity.Expense;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    @Query("""
            select coalesce(sum(e.amount), 0) from Expense e
            where e.expenseDate >= :fromDate and e.expenseDate <= :toDate
            """)
    BigDecimal sumBetween(@Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);

    @Query("select count(e) from Expense e where e.expenseDate >= :fromDate and e.expenseDate <= :toDate")
    long countBetween(@Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);

    @EntityGraph(attributePaths = "recordedBy")
    @Query("""
            select e from Expense e
            where (:fromDate is null or e.expenseDate >= :fromDate)
              and (:toDate is null or e.expenseDate <= :toDate)
            order by e.expenseDate desc, e.id desc
            """)
    Page<Expense> findFiltered(@Param("fromDate") LocalDate fromDate,
                               @Param("toDate") LocalDate toDate,
                               Pageable pageable);
}
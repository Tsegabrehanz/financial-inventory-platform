package com.example.finventory.repository;

import com.example.finventory.domain.FinancialTransaction;
import com.example.finventory.domain.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

/**
 * FinancialTransactionRepository
 *
 * <p><b>Responsibility:</b> data access for {@link FinancialTransaction},
 * including the aggregation query {@code AnalyticsService} builds the
 * per-currency dashboard breakdown from, and the pending-approval query
 * {@code TransactionService} exposes to approvers.</p>
 *
 * <p>Aggregation is deliberately grouped by {@code currency} (see {@code
 * sumByCurrencyAndTypeBetween}) rather than summed globally - summing
 * amounts across different currencies without a real conversion rate
 * would produce a meaningless number, so this project reports each
 * currency's totals separately instead of pretending to combine them.</p>
 */
public interface FinancialTransactionRepository extends JpaRepository<FinancialTransaction, Long> {

    List<FinancialTransaction> findTop20ByOrderByTimestampDesc();

    List<FinancialTransaction> findByTimestampBetween(Instant from, Instant to);

    List<FinancialTransaction> findByStatusOrderByTimestampAsc(TransactionStatus status);

    long countByStatus(TransactionStatus status);

    @Query("SELECT t.currency, t.type, COALESCE(SUM(t.amount), 0) FROM FinancialTransaction t "
            + "WHERE t.status = 'APPROVED' AND t.timestamp BETWEEN :from AND :to GROUP BY t.currency, t.type ORDER BY t.currency")
    List<Object[]> sumByCurrencyAndTypeBetween(@Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT t.category, t.type, t.currency, COALESCE(SUM(t.amount), 0) FROM FinancialTransaction t "
            + "WHERE t.status = 'APPROVED' AND t.timestamp BETWEEN :from AND :to GROUP BY t.category, t.type, t.currency ORDER BY t.category")
    List<Object[]> sumByCategoryBetween(@Param("from") Instant from, @Param("to") Instant to);
}

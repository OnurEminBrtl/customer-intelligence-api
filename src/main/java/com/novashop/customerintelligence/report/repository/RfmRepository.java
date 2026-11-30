package com.novashop.customerintelligence.report.repository;

import com.novashop.customerintelligence.customer.domain.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public interface RfmRepository extends Repository<Customer, UUID> {
    String AGGREGATE_SQL = """
            SELECT c.id AS "customerId",
                   CAST(:referenceDate AS date)
                       - CAST(MAX(o.ordered_at) AT TIME ZONE 'UTC' AS date) AS "recencyDays",
                   COUNT(o.id) AS "frequency",
                   COALESCE(SUM(o.total_amount), 0.00) AS "monetary"
            FROM customers c
            LEFT JOIN orders o ON o.customer_id = c.id
                AND o.status = 'COMPLETED'
                AND o.currency = :currency
                AND o.ordered_at >= :windowStart
                AND o.ordered_at < :windowEndExclusive
            GROUP BY c.id
            """;

    @Query(value = AGGREGATE_SQL + " ORDER BY c.id", countQuery = "SELECT COUNT(*) FROM customers", nativeQuery = true)
    Page<RfmAggregate> aggregate(@Param("referenceDate") LocalDate referenceDate,
                                 @Param("currency") String currency,
                                 @Param("windowStart") Instant windowStart,
                                 @Param("windowEndExclusive") Instant windowEndExclusive,
                                 Pageable pageable);
}

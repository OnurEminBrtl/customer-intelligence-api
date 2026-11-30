package com.novashop.customerintelligence.segmentation.repository;

import com.novashop.customerintelligence.customer.domain.Customer;
import com.novashop.customerintelligence.report.repository.RfmRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface SegmentationRepository extends Repository<Customer, UUID> {
    // The approved rfm-v1 thresholds and precedence live here once, for all three endpoints.
    String CLASSIFIED_SQL = "WITH rfm AS (" + RfmRepository.AGGREGATE_SQL + """
            ), thresholds AS (
                SELECT CASE :currency WHEN 'PLN' THEN 100.00 WHEN 'EUR' THEN 25.00 WHEN 'TRY' THEN 1000.00 END AS m2,
                       CASE :currency WHEN 'PLN' THEN 500.00 WHEN 'EUR' THEN 125.00 WHEN 'TRY' THEN 5000.00 END AS m3,
                       CASE :currency WHEN 'PLN' THEN 1000.00 WHEN 'EUR' THEN 250.00 WHEN 'TRY' THEN 10000.00 END AS m4,
                       CASE :currency WHEN 'PLN' THEN 2000.00 WHEN 'EUR' THEN 500.00 WHEN 'TRY' THEN 20000.00 END AS m5
            ), scored AS (
                SELECT rfm.*,
                       CASE WHEN frequency = 0 THEN NULL
                            WHEN "recencyDays" <= 7 THEN 5 WHEN "recencyDays" <= 30 THEN 4
                            WHEN "recencyDays" <= 60 THEN 3 WHEN "recencyDays" <= 90 THEN 2 ELSE 1 END AS "recencyScore",
                       CASE WHEN frequency = 0 THEN NULL
                            WHEN frequency >= 10 THEN 5 WHEN frequency >= 5 THEN 4
                            WHEN frequency >= 3 THEN 3 WHEN frequency >= 2 THEN 2 ELSE 1 END AS "frequencyScore",
                       CASE WHEN frequency = 0 THEN NULL
                            WHEN monetary >= m5 THEN 5 WHEN monetary >= m4 THEN 4
                            WHEN monetary >= m3 THEN 3 WHEN monetary >= m2 THEN 2 ELSE 1 END AS "monetaryScore"
                FROM rfm CROSS JOIN thresholds
            ), classified AS (
                SELECT scored.*,
                       CASE WHEN frequency = 0 OR "recencyDays" > 90 THEN 'INACTIVE'
                            WHEN "recencyDays" > 30 THEN 'AT_RISK'
                            WHEN "recencyScore" >= 4 AND "frequencyScore" >= 4 AND "monetaryScore" >= 4 THEN 'VIP'
                            WHEN frequency = 1 THEN 'NEW' ELSE 'LOYAL' END AS segment
                FROM scored
            )
            """;
    String FILTER_SQL = " WHERE (CAST(:segment AS varchar) IS NULL OR segment = CAST(:segment AS varchar)) ";
    String ROWS_SQL = CLASSIFIED_SQL + "SELECT * FROM classified" + FILTER_SQL + " ORDER BY \"customerId\"";

    @Query(value = ROWS_SQL, countQuery = CLASSIFIED_SQL + "SELECT COUNT(*) FROM classified" + FILTER_SQL, nativeQuery = true)
    Page<SegmentAggregate> classify(@Param("referenceDate") LocalDate referenceDate,
            @Param("currency") String currency, @Param("windowStart") Instant windowStart,
            @Param("windowEndExclusive") Instant windowEndExclusive, @Param("segment") String segment,
            Pageable pageable);

    @Query(value = ROWS_SQL, nativeQuery = true)
    List<SegmentAggregate> exportRows(@Param("referenceDate") LocalDate referenceDate,
            @Param("currency") String currency, @Param("windowStart") Instant windowStart,
            @Param("windowEndExclusive") Instant windowEndExclusive, @Param("segment") String segment,
            Pageable pageable);

    @Query(value = CLASSIFIED_SQL + """
            SELECT segment, COUNT(*) AS "customerCount", SUM(frequency) AS "eligibleOrderCount",
                   SUM(monetary) AS monetary
            FROM classified
            """ + FILTER_SQL + " GROUP BY segment", nativeQuery = true)
    List<SegmentSummaryAggregate> summarize(@Param("referenceDate") LocalDate referenceDate,
            @Param("currency") String currency, @Param("windowStart") Instant windowStart,
            @Param("windowEndExclusive") Instant windowEndExclusive, @Param("segment") String segment);
}

package com.novashop.customerintelligence.report;

import com.novashop.customerintelligence.PostgresIntegrationTest;
import com.novashop.customerintelligence.report.dto.CustomerRfmResponse;
import com.novashop.customerintelligence.report.dto.RfmReportResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RfmApiIT extends PostgresIntegrationTest {
    private static final String BASE = "/api/v1/reports/rfm?referenceDate=2026-01-10&currency=";
    @Autowired
    private TestRestTemplate http;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void clearDedicatedTestDatabase() {
        jdbc.update("DELETE FROM orders");
        jdbc.update("DELETE FROM customers");
    }

    @Test
    void emptyDatabaseReturnsAnEmptyReportWithExplicitWindow() {
        var report = report("PLN", "");
        assertThat(report.content()).isEmpty();
        assertThat(report.totalElements()).isZero();
        assertThat(report.lookbackDays()).isEqualTo(365);
        assertThat(report.windowStart()).isEqualTo(Instant.parse("2025-01-11T00:00:00Z"));
        assertThat(report.windowEndExclusive()).isEqualTo(Instant.parse("2026-01-11T00:00:00Z"));
    }

    @Test
    void includesOnlyCompletedOrdersInSelectedCurrencyAndKeepsCustomersWithoutEligiblePurchases() {
        var buyer = customer();
        var noOrders = customer();
        var onlyOtherCurrency = customer();
        order(buyer, "10.10", "PLN", "COMPLETED", "2026-01-09T12:00:00Z");
        order(buyer, "20.20", "PLN", "COMPLETED", "2026-01-10T12:00:00Z");
        for (var status : new String[]{"PLACED", "CANCELLED", "REFUNDED"}) {
            order(buyer, "900.00", "PLN", status, "2026-01-10T13:00:00Z");
        }
        order(buyer, "900.00", "EUR", "COMPLETED", "2026-01-10T13:00:00Z");
        order(onlyOtherCurrency, "900.00", "TRY", "COMPLETED", "2026-01-10T13:00:00Z");
        var deleted = order(buyer, "900.00", "PLN", "COMPLETED", "2026-01-10T14:00:00Z");
        jdbc.update("DELETE FROM orders WHERE id = ?", deleted);

        var report = report("PLN", "");
        var row = row(report, buyer);
        assertThat(row.recencyDays()).isZero();
        assertThat(row.frequency()).isEqualTo(2);
        assertThat(row.monetary()).isEqualByComparingTo("30.30");
        for (var id : new UUID[]{noOrders, onlyOtherCurrency}) {
            var empty = row(report, id);
            assertThat(empty.recencyDays()).isNull();
            assertThat(empty.frequency()).isZero();
            assertThat(empty.monetary()).isEqualByComparingTo("0.00");
        }
        assertThat(report.totalElements()).isEqualTo(3);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM orders", Long.class)).isEqualTo(7);
    }

    @Test
    void usesInclusiveStartAndExclusiveEndInUtcAtMicrosecondBoundaries() {
        var id = customer();
        order(id, "100.00", "PLN", "COMPLETED", "2026-01-07T23:59:59.999999Z");
        order(id, "1.00", "PLN", "COMPLETED", "2026-01-08T00:00:00Z");
        order(id, "2.00", "PLN", "COMPLETED", "2026-01-10T23:59:59.999999Z");
        order(id, "100.00", "PLN", "COMPLETED", "2026-01-11T00:00:00Z");
        // This is January 10 in UTC, despite the January 11 offset date.
        order(id, "3.00", "PLN", "COMPLETED", "2026-01-11T01:00:00+03:00");
        var row = row(report("PLN", "&lookbackDays=3"), id);
        assertThat(row.frequency()).isEqualTo(3);
        assertThat(row.monetary()).isEqualByComparingTo("6.00");
        assertThat(row.recencyDays()).isZero();
    }

    @Test
    void recencyCountsUtcCalendarDaysAndRespectsOneDayWindow() {
        var id = customer();
        order(id, "1.00", "PLN", "COMPLETED", "2026-01-09T23:59:59.999999Z");
        assertThat(row(report("PLN", "&lookbackDays=2"), id).recencyDays()).isEqualTo(1);
        var oneDay = row(report("PLN", "&lookbackDays=1"), id);
        assertThat(oneDay.recencyDays()).isNull();
        assertThat(oneDay.frequency()).isZero();
    }

    @Test
    void neverMixesCurrenciesOrLosesCentsAndSupportsLargeAggregates() {
        var id = customer();
        order(id, "0.10", "PLN", "COMPLETED", "2026-01-10T00:00:00Z");
        order(id, "0.20", "PLN", "COMPLETED", "2026-01-10T00:00:00Z");
        order(id, "999999999999.99", "EUR", "COMPLETED", "2026-01-10T00:00:00Z");
        order(id, "999999999999.99", "EUR", "COMPLETED", "2026-01-10T00:00:00Z");
        order(id, "50.00", "TRY", "COMPLETED", "2026-01-10T00:00:00Z");
        assertThat(row(report("PLN", ""), id).monetary()).isEqualByComparingTo("0.30");
        assertThat(row(report("EUR", ""), id).monetary()).isEqualByComparingTo("1999999999999.98");
        assertThat(row(report("TRY", ""), id).monetary()).isEqualByComparingTo("50.00");
    }

    @Test
    void paginatesAllCurrentCustomersIncludingThoseWithoutOrders() {
        for (int index = 0; index < 5; index++) { customer(); }
        var all = report("PLN", "&size=100");
        var first = report("PLN", "&size=2");
        var second = report("PLN", "&size=2&page=1");
        assertThat(first.totalElements()).isEqualTo(5);
        assertThat(first.totalPages()).isEqualTo(3);
        assertThat(first.content()).containsExactlyElementsOf(all.content().subList(0, 2));
        assertThat(second.content()).containsExactlyElementsOf(all.content().subList(2, 4));
        var beyond = report("PLN", "&size=2&page=10");
        assertThat(beyond.content()).isEmpty();
        assertThat(beyond.totalElements()).isEqualTo(5);
    }

    @Test
    void returns400ForInvalidBusinessParameters() {
        for (var query : new String[]{"&lookbackDays=0", "&lookbackDays=3661", "&page=-1", "&size=101"}) {
            assertThat(http.getForEntity(BASE + "PLN" + query, ProblemDetail.class).getStatusCode())
                    .isEqualTo(HttpStatus.BAD_REQUEST);
        }
        var future = LocalDate.now(ZoneOffset.UTC).plusDays(1);
        var response = http.getForEntity("/api/v1/reports/rfm?referenceDate=" + future + "&currency=PLN", ProblemDetail.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getProperties()).containsEntry("code", "INVALID_RFM_REQUEST");
    }

    private UUID customer() {
        var id = UUID.randomUUID();
        jdbc.update("INSERT INTO customers(id, first_name, last_name, email) VALUES (?, ?, ?, ?)",
                id, "Synthetic", "Customer", id + "@example.test");
        return id;
    }

    private UUID order(UUID customerId, String amount, String currency, String status, String date) {
        var id = UUID.randomUUID();
        jdbc.update("INSERT INTO orders(id,customer_id,total_amount,currency,status,ordered_at) VALUES (?,?,?,?,?,?)",
                id, customerId, new BigDecimal(amount), currency, status, OffsetDateTime.parse(date));
        return id;
    }

    private RfmReportResponse report(String currency, String query) {
        var response = http.getForEntity(BASE + currency + query, RfmReportResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody();
    }

    private CustomerRfmResponse row(RfmReportResponse report, UUID customerId) {
        return report.content().stream().filter(row -> row.customerId().equals(customerId)).findFirst().orElseThrow();
    }
}

package com.novashop.customerintelligence.segmentation;

import com.novashop.customerintelligence.PostgresIntegrationTest;
import com.novashop.customerintelligence.segmentation.domain.Segment;
import com.novashop.customerintelligence.segmentation.dto.CustomerSegmentResponse;
import com.novashop.customerintelligence.segmentation.dto.SegmentationResponse;
import com.novashop.customerintelligence.segmentation.dto.SegmentSummaryResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class SegmentationApiIT extends PostgresIntegrationTest {
    private static final LocalDate DATE = LocalDate.of(2026, 6, 30);
    private static final String QUERY = "?referenceDate=2026-06-30&currency=";
    @Autowired
    private TestRestTemplate http;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void clearDedicatedDatabase() {
        jdbc.update("DELETE FROM orders");
        jdbc.update("DELETE FROM customers");
    }

    @ParameterizedTest
    @CsvSource({"0,5,NEW", "7,5,NEW", "8,4,NEW", "30,4,NEW", "31,3,AT_RISK", "60,3,AT_RISK", "61,2,AT_RISK", "90,2,AT_RISK", "91,1,INACTIVE"})
    void recencyBoundariesAndPrecedenceAreExact(int days, int score, Segment segment) {
        var id = customer();
        orders(id, 1, "1.00", "PLN", days);
        var row = row(list("PLN", ""), id);
        assertThat(row.rScore()).isEqualTo(score);
        assertThat(row.segment()).isEqualTo(segment);
    }

    @ParameterizedTest
    @CsvSource({"1,1", "2,2", "3,3", "4,3", "5,4", "9,4", "10,5"})
    void frequencyBoundariesAreExact(int frequency, int score) {
        var id = customer();
        orders(id, frequency, "1.00", "PLN", 0);
        var row = row(list("PLN", ""), id);
        assertThat(row.fScore()).isEqualTo(score);
        assertThat(row.segment()).isEqualTo(frequency == 1 ? Segment.NEW : Segment.LOYAL);
    }

    static Stream<Arguments> monetaryBoundaries() {
        return Stream.of("PLN", "EUR", "TRY").flatMap(currency -> {
            var amounts = switch (currency) {
                case "PLN" -> new String[]{"100", "500", "1000", "2000"};
                case "EUR" -> new String[]{"25", "125", "250", "500"};
                default -> new String[]{"1000", "5000", "10000", "20000"};
            };
            var cases = new ArrayList<Arguments>();
            for (int index = 0; index < amounts.length; index++) {
                var threshold = new BigDecimal(amounts[index]);
                cases.add(Arguments.of(currency, threshold.subtract(new BigDecimal("0.01")).toPlainString(), index + 1));
                cases.add(Arguments.of(currency, threshold.toPlainString(), index + 2));
            }
            return cases.stream();
        });
    }

    @ParameterizedTest
    @MethodSource("monetaryBoundaries")
    void monetaryBoundariesUseTheSelectedCurrency(String currency, String amount, int score) {
        var id = customer();
        orders(id, 1, amount, currency, 0);
        assertThat(row(list(currency, ""), id).mScore()).isEqualTo(score);
    }

    @Test
    void coversEverySegmentAndKeepsInactiveNoPurchaseScoresNull() {
        var vip = customer(); orders(vip, 5, "200.00", "PLN", 0);
        var loyal = customer(); orders(loyal, 2, "10.00", "PLN", 0);
        var fresh = customer(); orders(fresh, 1, "5000.00", "PLN", 30);
        var risk = customer(); orders(risk, 10, "1000.00", "PLN", 31);
        var inactive = customer(); orders(inactive, 10, "1000.00", "PLN", 91);
        var empty = customer();
        var report = list("PLN", "");
        assertThat(report.policyVersion()).isEqualTo("rfm-v1");
        assertThat(report.content()).extracting(CustomerSegmentResponse::segment)
                .contains(Segment.values());
        assertThat(row(report, vip).segment()).isEqualTo(Segment.VIP);
        assertThat(row(report, loyal).segment()).isEqualTo(Segment.LOYAL);
        assertThat(row(report, fresh).segment()).isEqualTo(Segment.NEW);
        assertThat(row(report, risk).segment()).isEqualTo(Segment.AT_RISK);
        assertThat(row(report, inactive).segment()).isEqualTo(Segment.INACTIVE);
        assertThat(row(report, inactive).mScore()).isEqualTo(5);
        var noPurchase = row(report, empty);
        assertThat(noPurchase.segment()).isEqualTo(Segment.INACTIVE);
        assertThat(noPurchase.recencyDays()).isNull();
        assertThat(noPurchase.rScore()).isNull();
        assertThat(noPurchase.fScore()).isNull();
        assertThat(noPurchase.mScore()).isNull();
    }

    @Test
    void filtersBeforePagingAndUsesFullFilteredPopulationForSummaryAndCsv() {
        for (long number = 1; number <= 4; number++) { customer(new UUID(0, number)); }
        var first = customer(new UUID(0, 5)); orders(first, 5, "200.00", "PLN", 0);
        var second = customer(new UUID(0, 6)); orders(second, 5, "200.00", "PLN", 0);
        var page = list("PLN", "&segment=VIP&size=1");
        var next = list("PLN", "&segment=VIP&size=1&page=1");
        assertThat(page.totalElements()).isEqualTo(2);
        assertThat(page.totalPages()).isEqualTo(2);
        assertThat(page.content()).hasSize(1).allMatch(row -> row.segment() == Segment.VIP);
        assertThat(next.content()).hasSize(1).doesNotContainAnyElementsOf(page.content());
        var summary = summary("PLN", "&segment=VIP&size=1&page=1");
        assertThat(summary.customerCount()).isEqualTo(2);
        assertThat(summary.eligibleOrderCount()).isEqualTo(10);
        assertThat(summary.monetary()).isEqualByComparingTo("2000.00");
        assertThat(summary.segments().stream().filter(group -> group.segment() != Segment.VIP))
                .allMatch(group -> group.customerCount() == 0);
        var csv = csv("PLN", "&segment=VIP&size=1&page=1");
        assertThat(csv.split("\r\n")).hasSize(3);
        assertThat(csv).contains(first.toString(), second.toString(), "\"VIP\"");
        assertThat(csv).doesNotContain("=1+1", "@SUM(1)", "example.test", "first_name", "email");
        assertThat(list("PLN", "&segment=VIP&page=10&size=1").content()).isEmpty();
    }

    @Test
    void wholePopulationSummaryBalancesCountsOrdersAndMoney() {
        orders(customer(), 5, "200.00", "PLN", 0);
        orders(customer(), 2, "50.00", "PLN", 0);
        orders(customer(), 1, "25.00", "PLN", 0);
        orders(customer(), 3, "100.00", "PLN", 31);
        orders(customer(), 1, "10.00", "PLN", 91);
        customer();
        var summary = summary("PLN", "");
        assertThat(summary.customerCount()).isEqualTo(6);
        assertThat(summary.eligibleOrderCount()).isEqualTo(12);
        assertThat(summary.monetary()).isEqualByComparingTo("1435.00");
        assertThat(summary.segments()).hasSize(5);
        assertThat(summary.segments().stream().mapToLong(group -> group.customerCount()).sum()).isEqualTo(6);
        assertThat(summary.segments().stream().filter(group -> group.segment() == Segment.INACTIVE).findFirst().orElseThrow().customerCount())
                .isEqualTo(2);
    }

    @Test
    void currentStatusCurrencyAndWindowExclusionsMatchRawRfm() {
        var id = customer();
        orders(id, 1, "100.00", "PLN", 0);
        orders(id, 10, "10000.00", "EUR", 0);
        orders(id, 10, "10000.00", "PLN", 400);
        jdbc.update("INSERT INTO orders(id,customer_id,total_amount,currency,status,ordered_at) VALUES (?,?,?,?,?,?)",
                UUID.randomUUID(), id, new BigDecimal("9999.00"), "PLN", "REFUNDED", DATE.atStartOfDay().atOffset(ZoneOffset.UTC));
        var row = row(list("PLN", ""), id);
        assertThat(row.frequency()).isEqualTo(1);
        assertThat(row.monetary()).isEqualByComparingTo("100.00");
        assertThat(row.segment()).isEqualTo(Segment.NEW);
        assertThat(row(list("EUR", ""), id).segment()).isEqualTo(Segment.VIP);
        assertThat(row(list("TRY", ""), id).rScore()).isNull();
        var shortWindow = list("PLN", "&lookbackDays=1");
        assertThat(row(shortWindow, id).frequency()).isEqualTo(1);
    }

    @Test
    void emptySummaryAndCsvAreValid() {
        assertThat(list("PLN", "").content()).isEmpty();
        var summary = summary("PLN", "");
        assertThat(summary.customerCount()).isZero();
        assertThat(summary.segments()).hasSize(5).allMatch(group -> group.customerCount() == 0);
        assertThat(csv("PLN", "").split("\r\n")).hasSize(1);
    }

    @Test
    void exportAllowsExactly10000RowsAndRejects10001WithoutTruncation() {
        jdbc.update("""
                INSERT INTO customers(id,first_name,last_name,email)
                SELECT gen_random_uuid(),'Synthetic','Export','export-' || n || '@example.test'
                FROM generate_series(1,10000) AS fixture(n)
                """);
        assertThat(csv("PLN", "").split("\r\n")).hasSize(10001);
        customer();
        var rejected = http.getForEntity("/api/v1/reports/segments.csv" + QUERY + "PLN", ProblemDetail.class);
        assertThat(rejected.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(rejected.getBody().getProperties()).containsEntry("code", "EXPORT_LIMIT_EXCEEDED");
        assertThat(csv("PLN", "&segment=VIP").split("\r\n")).hasSize(1);
    }

    private UUID customer() { return customer(UUID.randomUUID()); }

    private UUID customer(UUID id) {
        jdbc.update("INSERT INTO customers(id,first_name,last_name,email) VALUES (?,?,?,?)",
                id, "=1+1", "@SUM(1)", id + "@example.test");
        return id;
    }

    private void orders(UUID id, int count, String amount, String currency, int daysAgo) {
        for (int index = 0; index < count; index++) {
            jdbc.update("INSERT INTO orders(id,customer_id,total_amount,currency,status,ordered_at) VALUES (?,?,?,?,?,?)",
                    UUID.randomUUID(), id, new BigDecimal(amount), currency, "COMPLETED",
                    DATE.minusDays(daysAgo).atTime(12,0).atOffset(ZoneOffset.UTC));
        }
    }

    private SegmentationResponse list(String currency, String extra) {
        var response = http.getForEntity("/api/v1/segments" + QUERY + currency + extra, SegmentationResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody();
    }

    private SegmentSummaryResponse summary(String currency, String extra) {
        var response = http.getForEntity("/api/v1/reports/segments" + QUERY + currency + extra, SegmentSummaryResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody();
    }

    private String csv(String currency, String extra) {
        var response = http.getForEntity("/api/v1/reports/segments.csv" + QUERY + currency + extra, byte[].class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getFirst("Content-Disposition")).contains("attachment", ".csv");
        assertThat(response.getHeaders().getCacheControl()).isEqualTo("no-store");
        return new String(response.getBody(), StandardCharsets.UTF_8);
    }

    private CustomerSegmentResponse row(SegmentationResponse report, UUID id) {
        return report.content().stream().filter(row -> row.customerId().equals(id)).findFirst().orElseThrow();
    }
}

package com.novashop.customerintelligence.demo;

import com.novashop.customerintelligence.PostgresIntegrationTest;
import com.novashop.customerintelligence.recommendation.dto.RecommendationResponse;
import com.novashop.customerintelligence.segmentation.domain.Segment;
import com.novashop.customerintelligence.segmentation.dto.SegmentationResponse;
import com.novashop.customerintelligence.segmentation.dto.SegmentSummaryResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DemoScenarioIT extends PostgresIntegrationTest {
    private static final String QUERY = "?referenceDate=2026-06-30&currency=PLN";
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
    void fixtureDemonstratesAllSegmentsAndRecommendationsWithoutMixingCurrencies() throws Exception {
        seed();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM customers", Long.class)).isEqualTo(6);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM orders", Long.class)).isEqualTo(16);
        var summary = http.getForObject("/api/v1/reports/segments" + QUERY, SegmentSummaryResponse.class);
        assertThat(summary.customerCount()).isEqualTo(6);
        assertThat(summary.eligibleOrderCount()).isEqualTo(12);
        assertThat(summary.monetary()).isEqualByComparingTo("1435.00");
        assertThat(summary.segments().stream().filter(row -> row.segment() == Segment.INACTIVE).findFirst().orElseThrow().customerCount())
                .isEqualTo(2);
        var segments = http.getForObject("/api/v1/segments" + QUERY, SegmentationResponse.class);
        assertThat(segments.content()).extracting(row -> row.segment()).contains(Segment.values());
        var recommendations = http.getForObject("/api/v1/recommendations" + QUERY, RecommendationResponse.class);
        assertThat(recommendations.recommendations()).hasSize(5);
        assertThat(recommendations.recommendations().stream().mapToLong(row -> row.audienceSize()).sum()).isEqualTo(6);
        assertThat(recommendations.requiresHumanReview()).isTrue();
        assertThat(recommendations.automatedSendingEnabled()).isFalse();
        var filtered = http.getForObject("/api/v1/recommendations" + QUERY + "&segment=AT_RISK", RecommendationResponse.class);
        assertThat(filtered.recommendations()).singleElement().satisfies(row -> {
            assertThat(row.segment()).isEqualTo(Segment.AT_RISK);
            assertThat(row.audienceSize()).isEqualTo(1);
            assertThat(row.campaignType()).isEqualTo("WIN_BACK_EXPERIMENT");
        });
        var euros = http.getForObject("/api/v1/reports/segments?referenceDate=2026-06-30&currency=EUR", SegmentSummaryResponse.class);
        assertThat(euros.eligibleOrderCount()).isEqualTo(1);
        assertThat(euros.monetary()).isEqualByComparingTo("500.00");
        var csv = http.getForObject("/api/v1/reports/segments.csv" + QUERY, String.class);
        assertThat(csv.split("\r\n")).hasSize(7);
        assertThat(csv).doesNotContain("example.test", "Demo", "email");

        assertThatThrownBy(this::seed).isInstanceOf(DataAccessException.class);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM customers", Long.class)).isEqualTo(6);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM orders", Long.class)).isEqualTo(16);
    }

    @Test
    void refusesNonEmptyTablesWithoutChangingExistingData() throws Exception {
        var id = UUID.randomUUID();
        jdbc.update("INSERT INTO customers(id,first_name,last_name,email) VALUES (?,?,?,?)", id, "Existing", "Synthetic", "existing@example.test");
        assertThatThrownBy(this::seed).isInstanceOf(DataAccessException.class);
        assertThat(jdbc.queryForObject("SELECT id FROM customers", UUID.class)).isEqualTo(id);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM orders", Long.class)).isZero();
    }

    @Test
    void emptyRecommendationsAndInvalidWindowsUseExistingReportSemantics() {
        var response = http.getForEntity("/api/v1/recommendations" + QUERY, RecommendationResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().recommendations()).hasSize(5).allMatch(row -> row.audienceSize() == 0);
        var invalid = http.getForEntity("/api/v1/recommendations" + QUERY + "&lookbackDays=0", ProblemDetail.class);
        assertThat(invalid.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(invalid.getBody().getProperties()).containsEntry("code", "INVALID_RFM_REQUEST");
    }

    private void seed() throws Exception {
        var sql = Files.readString(Path.of("demo/seed.sql"), StandardCharsets.UTF_8);
        jdbc.execute((ConnectionCallback<Void>) connection -> {
            try (var statement = connection.createStatement()) {
                statement.execute(sql);
            } catch (SQLException exception) {
                try (var rollback = connection.createStatement()) { rollback.execute("ROLLBACK"); }
                throw exception;
            }
            return null;
        });
    }
}

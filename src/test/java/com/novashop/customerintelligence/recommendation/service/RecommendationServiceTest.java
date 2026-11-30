package com.novashop.customerintelligence.recommendation.service;

import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.report.service.InvalidRfmRequestException;
import com.novashop.customerintelligence.segmentation.domain.Segment;
import com.novashop.customerintelligence.segmentation.dto.SegmentSummaryResponse;
import com.novashop.customerintelligence.segmentation.dto.SegmentTotals;
import com.novashop.customerintelligence.segmentation.service.SegmentationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {
    private static final LocalDate DATE = LocalDate.of(2026, 6, 30);
    @Mock
    private SegmentationService segmentationService;
    @InjectMocks
    private RecommendationService service;

    @ParameterizedTest
    @CsvSource({"VIP,VIP_EARLY_ACCESS", "LOYAL,LOYALTY_EXPERIMENT", "NEW,NEXT_PURCHASE_ONBOARDING",
            "AT_RISK,WIN_BACK_EXPERIMENT", "INACTIVE,REENGAGEMENT_REVIEW"})
    void mapsEverySegmentToReviewedGuidanceAndFilteredAudience(Segment segment, String type) {
        when(segmentationService.summary(DATE, CurrencyCode.PLN, 365, segment)).thenReturn(summary(segment, 7));
        var result = service.recommend(DATE, CurrencyCode.PLN, 365, segment);
        assertThat(result.requiresHumanReview()).isTrue();
        assertThat(result.automatedSendingEnabled()).isFalse();
        assertThat(result.segmentationPolicyVersion()).isEqualTo("rfm-v1");
        assertThat(result.recommendationPolicyVersion()).isEqualTo("campaign-v1");
        assertThat(result.recommendations()).singleElement().satisfies(row -> {
            assertThat(row.segment()).isEqualTo(segment);
            assertThat(row.audienceSize()).isEqualTo(7);
            assertThat(row.campaignType()).isEqualTo(type);
            assertThat(row.objective()).isNotBlank();
            assertThat(row.suggestedAction()).isNotBlank();
            assertThat(row.primaryKpi()).isNotBlank();
            assertThat(row.rationale()).isNotBlank();
        });
        verify(segmentationService).summary(DATE, CurrencyCode.PLN, 365, segment);
    }

    @Test
    void returnsStableGuidanceForAllSegmentsEvenWithNoAudience() {
        when(segmentationService.summary(DATE, CurrencyCode.PLN, 365, null)).thenReturn(summary(null, 0));
        var first = service.recommend(DATE, CurrencyCode.PLN, 365, null);
        assertThat(service.recommend(DATE, CurrencyCode.PLN, 365, null)).isEqualTo(first);
        assertThat(first.recommendations()).hasSize(5).allMatch(row -> row.audienceSize() == 0);
    }

    @Test
    void preservesExistingReportValidationFailure() {
        when(segmentationService.summary(DATE, CurrencyCode.PLN, 0, null)).thenThrow(new InvalidRfmRequestException());
        assertThatThrownBy(() -> service.recommend(DATE, CurrencyCode.PLN, 0, null))
                .isInstanceOf(InvalidRfmRequestException.class);
    }

    private SegmentSummaryResponse summary(Segment filter, long audience) {
        var groups = Arrays.stream(Segment.values()).map(segment -> new SegmentTotals(segment,
                filter == null || segment == filter ? audience : 0, 0, new BigDecimal("0.00"))).toList();
        return new SegmentSummaryResponse(DATE, 365, CurrencyCode.PLN, Instant.parse("2025-07-01T00:00:00Z"),
                Instant.parse("2026-07-01T00:00:00Z"), "rfm-v1", filter,
                groups.stream().mapToLong(SegmentTotals::customerCount).sum(), 0, new BigDecimal("0.00"), groups);
    }
}

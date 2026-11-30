package com.novashop.customerintelligence.recommendation.dto;

import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.segmentation.domain.Segment;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record RecommendationResponse(LocalDate referenceDate, int lookbackDays, CurrencyCode currency,
        Instant windowStart, Instant windowEndExclusive, String segmentationPolicyVersion,
        String recommendationPolicyVersion, Segment segmentFilter, boolean requiresHumanReview,
        boolean automatedSendingEnabled, List<CampaignRecommendation> recommendations) {
}

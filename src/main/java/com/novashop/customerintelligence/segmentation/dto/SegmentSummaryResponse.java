package com.novashop.customerintelligence.segmentation.dto;

import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.segmentation.domain.Segment;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record SegmentSummaryResponse(LocalDate referenceDate, int lookbackDays, CurrencyCode currency,
        Instant windowStart, Instant windowEndExclusive, String policyVersion, Segment segmentFilter,
        long customerCount, long eligibleOrderCount, BigDecimal monetary, List<SegmentTotals> segments) {
}

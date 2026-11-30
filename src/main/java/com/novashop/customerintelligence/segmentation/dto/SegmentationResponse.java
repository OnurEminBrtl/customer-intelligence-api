package com.novashop.customerintelligence.segmentation.dto;

import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.segmentation.domain.Segment;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record SegmentationResponse(LocalDate referenceDate, int lookbackDays, CurrencyCode currency,
        Instant windowStart, Instant windowEndExclusive, String policyVersion, Segment segmentFilter,
        List<CustomerSegmentResponse> content, int page, int size, long totalElements, int totalPages) {
}

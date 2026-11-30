package com.novashop.customerintelligence.segmentation.dto;

import com.novashop.customerintelligence.segmentation.domain.Segment;

import java.math.BigDecimal;

public record SegmentTotals(Segment segment, long customerCount, long eligibleOrderCount, BigDecimal monetary) {
}

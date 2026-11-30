package com.novashop.customerintelligence.segmentation.repository;

import java.math.BigDecimal;

public interface SegmentSummaryAggregate {
    String getSegment();
    long getCustomerCount();
    long getEligibleOrderCount();
    BigDecimal getMonetary();
}

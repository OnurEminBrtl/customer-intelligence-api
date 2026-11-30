package com.novashop.customerintelligence.segmentation.dto;

import com.novashop.customerintelligence.segmentation.domain.Segment;
import com.novashop.customerintelligence.segmentation.repository.SegmentAggregate;

import java.math.BigDecimal;
import java.util.UUID;

public record CustomerSegmentResponse(UUID customerId, Integer recencyDays, long frequency, BigDecimal monetary,
                                       Integer rScore, Integer fScore, Integer mScore, Segment segment) {
    public static CustomerSegmentResponse from(SegmentAggregate row) {
        return new CustomerSegmentResponse(row.getCustomerId(), row.getRecencyDays(), row.getFrequency(),
                row.getMonetary(), row.getRecencyScore(), row.getFrequencyScore(), row.getMonetaryScore(), Segment.valueOf(row.getSegment()));
    }
}

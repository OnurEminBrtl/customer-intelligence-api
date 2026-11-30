package com.novashop.customerintelligence.segmentation.repository;

import com.novashop.customerintelligence.report.repository.RfmAggregate;

public interface SegmentAggregate extends RfmAggregate {
    Integer getRecencyScore();
    Integer getFrequencyScore();
    Integer getMonetaryScore();
    String getSegment();
}

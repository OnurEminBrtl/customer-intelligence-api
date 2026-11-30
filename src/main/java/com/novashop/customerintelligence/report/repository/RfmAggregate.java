package com.novashop.customerintelligence.report.repository;

import java.math.BigDecimal;
import java.util.UUID;

public interface RfmAggregate {
    UUID getCustomerId();
    Integer getRecencyDays();
    long getFrequency();
    BigDecimal getMonetary();
}

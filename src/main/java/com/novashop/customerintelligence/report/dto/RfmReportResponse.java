package com.novashop.customerintelligence.report.dto;

import com.novashop.customerintelligence.order.domain.CurrencyCode;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record RfmReportResponse(LocalDate referenceDate, int lookbackDays, CurrencyCode currency,
                                Instant windowStart, Instant windowEndExclusive,
                                List<CustomerRfmResponse> content, int page, int size,
                                long totalElements, int totalPages) {
}

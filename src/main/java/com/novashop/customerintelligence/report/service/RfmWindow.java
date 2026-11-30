package com.novashop.customerintelligence.report.service;

import com.novashop.customerintelligence.order.domain.CurrencyCode;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

public record RfmWindow(LocalDate referenceDate, CurrencyCode currency, int lookbackDays,
                         Instant windowStart, Instant windowEndExclusive) {
    public static RfmWindow of(LocalDate referenceDate, CurrencyCode currency, int lookbackDays) {
        if (referenceDate == null || currency == null || lookbackDays < 1 || lookbackDays > 3660
                || referenceDate.getYear() < 1 || referenceDate.isAfter(LocalDate.now(ZoneOffset.UTC))) {
            throw new InvalidRfmRequestException();
        }
        var startDate = referenceDate.minusDays(lookbackDays - 1L);
        if (startDate.getYear() < 1) {
            throw new InvalidRfmRequestException();
        }
        return new RfmWindow(referenceDate, currency, lookbackDays,
                startDate.atStartOfDay(ZoneOffset.UTC).toInstant(),
                referenceDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant());
    }
}

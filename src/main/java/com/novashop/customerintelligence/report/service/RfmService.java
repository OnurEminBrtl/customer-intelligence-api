package com.novashop.customerintelligence.report.service;

import com.novashop.customerintelligence.customer.service.InvalidPaginationException;
import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.report.dto.CustomerRfmResponse;
import com.novashop.customerintelligence.report.dto.RfmReportResponse;
import com.novashop.customerintelligence.report.repository.RfmRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;

@Service
@Transactional(readOnly = true)
public class RfmService {
    private final RfmRepository repository;

    public RfmService(RfmRepository repository) {
        this.repository = repository;
    }

    public RfmReportResponse report(LocalDate referenceDate, CurrencyCode currency,
                                    int lookbackDays, int page, int size) {
        if (referenceDate == null || currency == null || lookbackDays < 1 || lookbackDays > 3660
                || referenceDate.getYear() < 1 || referenceDate.isAfter(LocalDate.now(ZoneOffset.UTC))) {
            throw new InvalidRfmRequestException();
        }
        var startDate = referenceDate.minusDays(lookbackDays - 1L);
        if (startDate.getYear() < 1) {
            throw new InvalidRfmRequestException();
        }
        if (page < 0 || size < 1 || size > 100) {
            throw new InvalidPaginationException();
        }
        var windowStart = startDate.atStartOfDay(ZoneOffset.UTC).toInstant();
        var windowEndExclusive = referenceDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        var result = repository.aggregate(referenceDate, currency.name(), windowStart, windowEndExclusive,
                PageRequest.of(page, size));
        var customers = result.map(row -> new CustomerRfmResponse(row.getCustomerId(), row.getRecencyDays(),
                row.getFrequency(), row.getMonetary()));
        return new RfmReportResponse(referenceDate, lookbackDays, currency, windowStart, windowEndExclusive,
                customers.getContent(), customers.getNumber(), customers.getSize(),
                customers.getTotalElements(), customers.getTotalPages());
    }
}

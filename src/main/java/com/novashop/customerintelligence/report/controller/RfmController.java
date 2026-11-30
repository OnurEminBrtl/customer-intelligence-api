package com.novashop.customerintelligence.report.controller;

import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.report.dto.RfmReportResponse;
import com.novashop.customerintelligence.report.service.RfmService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/reports/rfm")
public class RfmController {
    private final RfmService service;

    public RfmController(RfmService service) {
        this.service = service;
    }

    @GetMapping
    public RfmReportResponse report(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate referenceDate,
            @RequestParam CurrencyCode currency,
            @RequestParam(defaultValue = "365") int lookbackDays,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.report(referenceDate, currency, lookbackDays, page, size);
    }
}

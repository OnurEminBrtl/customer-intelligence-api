package com.novashop.customerintelligence.segmentation.controller;

import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.segmentation.domain.Segment;
import com.novashop.customerintelligence.segmentation.dto.SegmentationResponse;
import com.novashop.customerintelligence.segmentation.dto.SegmentSummaryResponse;
import com.novashop.customerintelligence.segmentation.service.SegmentationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@RestController
public class SegmentationController {
    private final SegmentationService service;

    public SegmentationController(SegmentationService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/segments")
    public SegmentationResponse list(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate referenceDate,
            @RequestParam CurrencyCode currency, @RequestParam(defaultValue = "365") int lookbackDays,
            @RequestParam(required = false) Segment segment, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.list(referenceDate, currency, lookbackDays, segment, page, size);
    }

    @GetMapping("/api/v1/reports/segments")
    public SegmentSummaryResponse summary(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate referenceDate,
            @RequestParam CurrencyCode currency, @RequestParam(defaultValue = "365") int lookbackDays,
            @RequestParam(required = false) Segment segment) {
        return service.summary(referenceDate, currency, lookbackDays, segment);
    }

    @GetMapping("/api/v1/reports/segments.csv")
    public ResponseEntity<byte[]> export(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate referenceDate,
            @RequestParam CurrencyCode currency, @RequestParam(defaultValue = "365") int lookbackDays,
            @RequestParam(required = false) Segment segment) {
        var data = service.export(referenceDate, currency, lookbackDays, segment);
        return ResponseEntity.ok().contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("segments-" + referenceDate + "-" + currency.name() + ".csv").build().toString())
                .cacheControl(CacheControl.noStore()).body(data);
    }
}

package com.novashop.customerintelligence.segmentation.service;

import com.novashop.customerintelligence.customer.service.InvalidPaginationException;
import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.report.service.RfmWindow;
import com.novashop.customerintelligence.segmentation.domain.Segment;
import com.novashop.customerintelligence.segmentation.dto.CustomerSegmentResponse;
import com.novashop.customerintelligence.segmentation.dto.SegmentationResponse;
import com.novashop.customerintelligence.segmentation.dto.SegmentSummaryResponse;
import com.novashop.customerintelligence.segmentation.dto.SegmentTotals;
import com.novashop.customerintelligence.segmentation.export.SegmentCsv;
import com.novashop.customerintelligence.segmentation.repository.SegmentationRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.EnumMap;

@Service
@Transactional(readOnly = true)
public class SegmentationService {
    public static final String POLICY_VERSION = "rfm-v1";
    public static final int MAX_EXPORT_ROWS = 10000;
    private final SegmentationRepository repository;

    public SegmentationService(SegmentationRepository repository) {
        this.repository = repository;
    }

    public SegmentationResponse list(LocalDate referenceDate, CurrencyCode currency, int lookbackDays,
                                      Segment segment, int page, int size) {
        var window = RfmWindow.of(referenceDate, currency, lookbackDays);
        if (page < 0 || size < 1 || size > 100) { throw new InvalidPaginationException(); }
        var result = repository.classify(referenceDate, currency.name(), window.windowStart(),
                window.windowEndExclusive(), filter(segment), PageRequest.of(page, size));
        var customers = result.map(CustomerSegmentResponse::from);
        return new SegmentationResponse(referenceDate, lookbackDays, currency, window.windowStart(),
                window.windowEndExclusive(), POLICY_VERSION, segment, customers.getContent(),
                customers.getNumber(), customers.getSize(), customers.getTotalElements(), customers.getTotalPages());
    }

    public SegmentSummaryResponse summary(LocalDate referenceDate, CurrencyCode currency, int lookbackDays, Segment segment) {
        var window = RfmWindow.of(referenceDate, currency, lookbackDays);
        var totals = new EnumMap<Segment, SegmentTotals>(Segment.class);
        for (var value : Segment.values()) {
            totals.put(value, new SegmentTotals(value, 0, 0, new BigDecimal("0.00")));
        }
        for (var row : repository.summarize(referenceDate, currency.name(), window.windowStart(),
                window.windowEndExclusive(), filter(segment))) {
            var value = Segment.valueOf(row.getSegment());
            totals.put(value, new SegmentTotals(value, row.getCustomerCount(), row.getEligibleOrderCount(), row.getMonetary()));
        }
        var groups = Arrays.stream(Segment.values()).map(totals::get).toList();
        long customers = groups.stream().mapToLong(SegmentTotals::customerCount).sum();
        long orders = groups.stream().mapToLong(SegmentTotals::eligibleOrderCount).sum();
        var monetary = groups.stream().map(SegmentTotals::monetary).reduce(new BigDecimal("0.00"), BigDecimal::add);
        return new SegmentSummaryResponse(referenceDate, lookbackDays, currency, window.windowStart(),
                window.windowEndExclusive(), POLICY_VERSION, segment, customers, orders, monetary, groups);
    }

    public byte[] export(LocalDate referenceDate, CurrencyCode currency, int lookbackDays, Segment segment) {
        var window = RfmWindow.of(referenceDate, currency, lookbackDays);
        var rows = repository.exportRows(referenceDate, currency.name(), window.windowStart(),
                window.windowEndExclusive(), filter(segment), PageRequest.of(0, MAX_EXPORT_ROWS + 1));
        if (rows.size() > MAX_EXPORT_ROWS) { throw new ExportLimitExceededException(); }
        return SegmentCsv.encode(window, POLICY_VERSION, rows.stream().map(CustomerSegmentResponse::from).toList());
    }

    private String filter(Segment segment) {
        return segment == null ? null : segment.name();
    }
}

package com.novashop.customerintelligence.recommendation.controller;

import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.recommendation.dto.RecommendationResponse;
import com.novashop.customerintelligence.recommendation.service.RecommendationService;
import com.novashop.customerintelligence.segmentation.domain.Segment;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
public class RecommendationController {
    private final RecommendationService service;

    public RecommendationController(RecommendationService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/recommendations")
    public RecommendationResponse recommend(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate referenceDate,
            @RequestParam CurrencyCode currency, @RequestParam(defaultValue = "365") int lookbackDays,
            @RequestParam(required = false) Segment segment) {
        return service.recommend(referenceDate, currency, lookbackDays, segment);
    }
}

package com.novashop.customerintelligence.recommendation.service;

import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.recommendation.dto.CampaignRecommendation;
import com.novashop.customerintelligence.recommendation.dto.RecommendationResponse;
import com.novashop.customerintelligence.segmentation.domain.Segment;
import com.novashop.customerintelligence.segmentation.dto.SegmentTotals;
import com.novashop.customerintelligence.segmentation.service.SegmentationService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class RecommendationService {
    public static final String POLICY_VERSION = "campaign-v1";
    private final SegmentationService segmentationService;

    public RecommendationService(SegmentationService segmentationService) {
        this.segmentationService = segmentationService;
    }

    public RecommendationResponse recommend(LocalDate referenceDate, CurrencyCode currency, int lookbackDays, Segment segment) {
        var summary = segmentationService.summary(referenceDate, currency, lookbackDays, segment);
        var recommendations = summary.segments().stream()
                .filter(group -> segment == null || group.segment() == segment)
                .map(this::recommendationFor).toList();
        return new RecommendationResponse(summary.referenceDate(), summary.lookbackDays(), summary.currency(),
                summary.windowStart(), summary.windowEndExclusive(), summary.policyVersion(), POLICY_VERSION,
                segment, true, false, recommendations);
    }

    private CampaignRecommendation recommendationFor(SegmentTotals group) {
        return switch (group.segment()) {
            case VIP -> new CampaignRecommendation(group.segment(), group.customerCount(), "VIP_EARLY_ACCESS",
                    "Recognize recent high-value repeat purchasing.",
                    "Test early access to a relevant launch with a permission-checked audience.",
                    "Next purchase rate",
                    "Recent repeat purchases and high spend under the selected segmentation policy.");
            case LOYAL -> new CampaignRecommendation(group.segment(), group.customerCount(), "LOYALTY_EXPERIMENT",
                    "Support continued repeat purchasing.",
                    "Test a relevant loyalty benefit after reviewing budget and contact permissions.",
                    "Repeat purchase rate",
                    "Recent repeat purchasing without meeting every VIP threshold.");
            case NEW -> new CampaignRecommendation(group.segment(), group.customerCount(), "NEXT_PURCHASE_ONBOARDING",
                    "Help recent single-purchase customers find a relevant next step.",
                    "Test useful onboarding content or complementary product guidance with eligible customers.",
                    "Next purchase rate",
                    "One recent eligible purchase in this window; lifetime purchase history is not inferred.");
            case AT_RISK -> new CampaignRecommendation(group.segment(), group.customerCount(), "WIN_BACK_EXPERIMENT",
                    "Explore whether less-recent purchasers can be re-engaged.",
                    "Test a small value-reminder or preference-feedback campaign after permission review.",
                    "Reactivation rate",
                    "The latest eligible purchase is 31-90 days before the reference date.");
            case INACTIVE -> new CampaignRecommendation(group.segment(), group.customerCount(), "REENGAGEMENT_REVIEW",
                    "Understand inactivity before choosing activation or reactivation.",
                    "Review purchase history, data freshness and contact permission before selecting an experiment.",
                    "Permission-checked audience coverage",
                    "No eligible purchase or an older purchase; this alone does not prove churn or a prior purchase.");
        };
    }
}

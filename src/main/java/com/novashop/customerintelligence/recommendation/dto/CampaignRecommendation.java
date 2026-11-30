package com.novashop.customerintelligence.recommendation.dto;

import com.novashop.customerintelligence.segmentation.domain.Segment;

public record CampaignRecommendation(Segment segment, long audienceSize, String campaignType,
        String objective, String suggestedAction, String primaryKpi, String rationale) {
}

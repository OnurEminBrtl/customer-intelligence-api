package com.novashop.customerintelligence.campaign.dto;
import com.novashop.customerintelligence.campaign.domain.*;
import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.segmentation.domain.Segment;
import java.math.BigDecimal;
import java.time.*;
import java.util.UUID;
public record CampaignResponse(UUID id, String name, String objective, Segment segment, CampaignChannel channel,
        BigDecimal budget, CurrencyCode currency, LocalDate startDate, LocalDate endDate, LocalDate referenceDate,
        int lookbackDays, CampaignStatus status, Long audienceCountAtActivation, Instant activatedAt,
        Instant createdAt, Instant updatedAt, long version) {
    public static CampaignResponse from(Campaign c) {
        return new CampaignResponse(c.getId(),c.getName(),c.getObjective(),c.getSegment(),c.getChannel(),c.getBudget(),
                c.getCurrency(),c.getStartDate(),c.getEndDate(),c.getReferenceDate(),c.getLookbackDays(),c.getStatus(),
                c.getAudienceCountAtActivation(),c.getActivatedAt(),c.getCreatedAt(),c.getUpdatedAt(),c.getVersion());
    }
}

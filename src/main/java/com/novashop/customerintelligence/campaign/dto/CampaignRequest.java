package com.novashop.customerintelligence.campaign.dto;
import com.novashop.customerintelligence.campaign.domain.CampaignChannel;
import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.segmentation.domain.Segment;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
public record CampaignRequest(
        @NotBlank @Size(max=120) String name,
        @NotBlank @Size(max=1000) String objective,
        @NotNull Segment segment, @NotNull CampaignChannel channel,
        @NotNull @DecimalMin("0.00") @Digits(integer=12,fraction=2) BigDecimal budget,
        @NotNull CurrencyCode currency, @NotNull LocalDate startDate, @NotNull LocalDate endDate,
        @NotNull LocalDate referenceDate, @Min(1) @Max(3660) int lookbackDays,
        @NotNull @Min(0) Long version) {
    public CampaignRequest {
        name = name == null ? null : name.strip();
        objective = objective == null ? null : objective.strip();
    }
}

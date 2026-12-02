package com.novashop.customerintelligence.campaign.dto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record ResultsRequest(@NotNull @Min(0) Long version, @NotNull @Valid Arm a, @NotNull @Valid Arm b) {
    public record Arm(@com.fasterxml.jackson.annotation.JsonProperty(required=true) @Min(0) @Max(1000000000) long exposed, @Min(0) @Max(1000000000) @com.fasterxml.jackson.annotation.JsonProperty(required=true) long conversions,
            @Min(0) @Max(1000000000) @com.fasterxml.jackson.annotation.JsonProperty(required=true) long newCustomers,
            @NotNull @DecimalMin("0.00") @Digits(integer=12,fraction=2) BigDecimal spend,
            @NotNull @DecimalMin("0.00") @Digits(integer=12,fraction=2) BigDecimal revenue) { }
}

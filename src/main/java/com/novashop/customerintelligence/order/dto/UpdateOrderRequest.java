package com.novashop.customerintelligence.order.dto;

import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.order.domain.OrderStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

import java.math.BigDecimal;
import java.time.Instant;

public record UpdateOrderRequest(
        @NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal totalAmount,
        @NotNull CurrencyCode currency,
        @NotNull @PastOrPresent Instant orderedAt,
        @NotNull OrderStatus status) {
}

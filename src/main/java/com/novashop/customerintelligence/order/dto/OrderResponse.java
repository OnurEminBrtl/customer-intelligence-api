package com.novashop.customerintelligence.order.dto;

import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.order.domain.OrderStatus;
import com.novashop.customerintelligence.order.domain.PurchaseOrder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderResponse(UUID id, UUID customerId, BigDecimal totalAmount, CurrencyCode currency,
                            Instant orderedAt, OrderStatus status, Instant createdAt, Instant updatedAt) {
    public static OrderResponse from(PurchaseOrder order) {
        return new OrderResponse(order.getId(), order.getCustomer().getId(), order.getTotalAmount(),
                order.getCurrency(), order.getOrderedAt(), order.getStatus(), order.getCreatedAt(), order.getUpdatedAt());
    }
}

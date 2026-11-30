package com.novashop.customerintelligence.order.domain;

import com.novashop.customerintelligence.customer.domain.Customer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PurchaseOrderTest {
    private static final Instant ORDERED_AT = Instant.parse("2026-01-01T00:00:00Z");

    private PurchaseOrder placed() {
        return new PurchaseOrder(new Customer("Demo", "Customer", "demo@example.test"),
                new BigDecimal("12.30"), CurrencyCode.PLN, ORDERED_AT);
    }

    @ParameterizedTest
    @CsvSource({"PLACED,COMPLETED", "PLACED,CANCELLED", "COMPLETED,REFUNDED"})
    void acceptsApprovedStatusTransitions(OrderStatus current, OrderStatus next) {
        var order = placed();
        if (current == OrderStatus.COMPLETED) {
            order.update(order.getTotalAmount(), order.getCurrency(), ORDERED_AT, current);
        }
        order.update(order.getTotalAmount(), order.getCurrency(), ORDERED_AT, next);
        assertThat(order.getStatus()).isEqualTo(next);
    }

    @ParameterizedTest
    @CsvSource({"COMPLETED,PLACED", "COMPLETED,CANCELLED", "CANCELLED,COMPLETED", "REFUNDED,COMPLETED"})
    void rejectsRegressionsAndTerminalStateChanges(OrderStatus current, OrderStatus next) {
        var order = placed();
        if (current == OrderStatus.REFUNDED) {
            order.update(order.getTotalAmount(), order.getCurrency(), ORDERED_AT, OrderStatus.COMPLETED);
        }
        order.update(order.getTotalAmount(), order.getCurrency(), ORDERED_AT, current);
        assertThatThrownBy(() -> order.update(order.getTotalAmount(), order.getCurrency(), ORDERED_AT, next))
                .isInstanceOf(InvalidOrderChangeException.class);
        assertThat(order.getStatus()).isEqualTo(current);
    }

    @Test
    void allowsPlacedDetailsEditAndPreservesExactCents() {
        var order = placed();
        order.update(new BigDecimal("0.10"), CurrencyCode.EUR, ORDERED_AT, OrderStatus.PLACED);
        assertThat(order.getTotalAmount()).isEqualTo(new BigDecimal("0.10"));
        assertThat(order.getCurrency()).isEqualTo(CurrencyCode.EUR);
    }

    @Test
    void completedPurchaseDetailsCannotBeChangedDuringRefund() {
        var order = placed();
        order.update(order.getTotalAmount(), order.getCurrency(), ORDERED_AT, OrderStatus.COMPLETED);
        assertThatThrownBy(() -> order.update(new BigDecimal("1.00"), CurrencyCode.PLN, ORDERED_AT, OrderStatus.REFUNDED))
                .isInstanceOf(InvalidOrderChangeException.class);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(order.getTotalAmount()).isEqualTo(new BigDecimal("12.30"));
    }

    @Test
    void repeatingSameStatusAndDetailsIsIdempotent() {
        var order = placed();
        order.update(order.getTotalAmount(), order.getCurrency(), ORDERED_AT, OrderStatus.COMPLETED);
        order.update(order.getTotalAmount(), order.getCurrency(), ORDERED_AT, OrderStatus.COMPLETED);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }
}

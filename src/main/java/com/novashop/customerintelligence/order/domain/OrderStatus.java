package com.novashop.customerintelligence.order.domain;

public enum OrderStatus {
    PLACED, COMPLETED, CANCELLED, REFUNDED;

    public boolean canTransitionTo(OrderStatus next) {
        return this == next || switch (this) {
            case PLACED -> next == COMPLETED || next == CANCELLED;
            case COMPLETED -> next == REFUNDED;
            case CANCELLED, REFUNDED -> false;
        };
    }
}

package com.novashop.customerintelligence.order.domain;

public class InvalidOrderChangeException extends RuntimeException {
    public InvalidOrderChangeException() {
        super("Invalid status transition or an attempt to edit a non-placed order's purchase details.");
    }
}

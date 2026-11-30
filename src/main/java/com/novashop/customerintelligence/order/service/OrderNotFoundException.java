package com.novashop.customerintelligence.order.service;

public class OrderNotFoundException extends RuntimeException {
    public OrderNotFoundException() {
        super("Order was not found.");
    }
}

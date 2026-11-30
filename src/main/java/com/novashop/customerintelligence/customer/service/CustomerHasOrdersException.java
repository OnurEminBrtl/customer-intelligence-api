package com.novashop.customerintelligence.customer.service;

public class CustomerHasOrdersException extends RuntimeException {
    public CustomerHasOrdersException() {
        super("A customer with orders cannot be deleted.");
    }
}

package com.novashop.customerintelligence.customer.service;

public class InvalidPaginationException extends RuntimeException {
    public InvalidPaginationException() {
        super("Page must be non-negative and size must be between 1 and 100.");
    }
}

package com.novashop.customerintelligence.customer.service;

public class DuplicateEmailException extends RuntimeException {
    public DuplicateEmailException() {
        super("A customer with this email already exists.");
    }
}

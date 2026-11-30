package com.novashop.customerintelligence.customer.dto;

import com.novashop.customerintelligence.customer.domain.Customer;

import java.time.Instant;
import java.util.UUID;

public record CustomerResponse(UUID id, String firstName, String lastName, String email,
                               Instant createdAt, Instant updatedAt) {
    public static CustomerResponse from(Customer customer) {
        return new CustomerResponse(customer.getId(), customer.getFirstName(), customer.getLastName(),
                customer.getEmail(), customer.getCreatedAt(), customer.getUpdatedAt());
    }
}

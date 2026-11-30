package com.novashop.customerintelligence.customer.service;

import com.novashop.customerintelligence.customer.domain.Customer;
import com.novashop.customerintelligence.customer.dto.CustomerPageResponse;
import com.novashop.customerintelligence.customer.dto.CustomerRequest;
import com.novashop.customerintelligence.customer.dto.CustomerResponse;
import com.novashop.customerintelligence.customer.repository.CustomerRepository;
import com.novashop.customerintelligence.common.error.DatabaseConstraints;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class CustomerService {
    private final CustomerRepository repository;

    public CustomerService(CustomerRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        if (repository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateEmailException();
        }
        var customer = new Customer(request.firstName(), request.lastName(), request.email());
        return CustomerResponse.from(save(customer));
    }

    public CustomerResponse get(UUID id) {
        return CustomerResponse.from(find(id));
    }

    public CustomerPageResponse list(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new InvalidPaginationException();
        }
        var result = repository.findAll(PageRequest.of(page, size, Sort.by("createdAt", "id")));
        return new CustomerPageResponse(result.map(CustomerResponse::from).getContent(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public CustomerResponse update(UUID id, CustomerRequest request) {
        var customer = find(id);
        if (repository.existsByEmailIgnoreCaseAndIdNot(request.email(), id)) {
            throw new DuplicateEmailException();
        }
        customer.updateDetails(request.firstName(), request.lastName(), request.email());
        return CustomerResponse.from(save(customer));
    }

    @Transactional
    public void delete(UUID id) {
        var customer = find(id);
        try {
            repository.delete(customer);
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            if (DatabaseConstraints.isViolation(exception, "fk_orders_customer")) {
                throw new CustomerHasOrdersException();
            }
            throw exception;
        }
    }

    private Customer find(UUID id) {
        return repository.findById(id).orElseThrow(CustomerNotFoundException::new);
    }

    private Customer save(Customer customer) {
        try {
            // Flush here so a concurrent duplicate is translated inside this transaction.
            return repository.saveAndFlush(customer);
        } catch (DataIntegrityViolationException exception) {
            if (DatabaseConstraints.isViolation(exception, "uk_customers_email")) {
                throw new DuplicateEmailException();
            }
            throw exception;
        }
    }
}

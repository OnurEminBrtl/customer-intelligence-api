package com.novashop.customerintelligence.order.service;

import com.novashop.customerintelligence.common.error.DatabaseConstraints;
import com.novashop.customerintelligence.customer.repository.CustomerRepository;
import com.novashop.customerintelligence.customer.service.CustomerNotFoundException;
import com.novashop.customerintelligence.customer.service.InvalidPaginationException;
import com.novashop.customerintelligence.order.domain.PurchaseOrder;
import com.novashop.customerintelligence.order.dto.CreateOrderRequest;
import com.novashop.customerintelligence.order.dto.OrderPageResponse;
import com.novashop.customerintelligence.order.dto.OrderResponse;
import com.novashop.customerintelligence.order.dto.UpdateOrderRequest;
import com.novashop.customerintelligence.order.repository.OrderRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class OrderService {
    private final OrderRepository repository;
    private final CustomerRepository customerRepository;

    public OrderService(OrderRepository repository, CustomerRepository customerRepository) {
        this.repository = repository;
        this.customerRepository = customerRepository;
    }

    @Transactional
    public OrderResponse create(CreateOrderRequest request) {
        var customer = customerRepository.findById(request.customerId()).orElseThrow(CustomerNotFoundException::new);
        var order = new PurchaseOrder(customer, request.totalAmount(), request.currency(), request.orderedAt());
        try {
            return OrderResponse.from(repository.saveAndFlush(order));
        } catch (DataIntegrityViolationException exception) {
            if (DatabaseConstraints.isViolation(exception, "fk_orders_customer")) {
                throw new CustomerNotFoundException();
            }
            throw exception;
        }
    }

    public OrderResponse get(UUID id) {
        return OrderResponse.from(find(id));
    }

    public OrderPageResponse list(UUID customerId, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new InvalidPaginationException();
        }
        var pageable = PageRequest.of(page, size, Sort.by("orderedAt", "id"));
        var result = customerId == null ? repository.findAll(pageable) : repository.findByCustomerId(customerId, pageable);
        return new OrderPageResponse(result.map(OrderResponse::from).getContent(), result.getNumber(),
                result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public OrderResponse update(UUID id, UpdateOrderRequest request) {
        var order = find(id);
        order.update(request.totalAmount(), request.currency(), request.orderedAt(), request.status());
        return OrderResponse.from(repository.saveAndFlush(order));
    }

    @Transactional
    public void delete(UUID id) {
        repository.delete(find(id));
        repository.flush();
    }

    private PurchaseOrder find(UUID id) {
        return repository.findById(id).orElseThrow(OrderNotFoundException::new);
    }
}

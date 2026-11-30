package com.novashop.customerintelligence.order.repository;

import com.novashop.customerintelligence.order.domain.PurchaseOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrderRepository extends JpaRepository<PurchaseOrder, UUID> {
    Page<PurchaseOrder> findByCustomerId(UUID customerId, Pageable pageable);
}

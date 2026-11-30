package com.novashop.customerintelligence.order.domain;

import com.novashop.customerintelligence.customer.domain.Customer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Entity
@Table(name = "orders")
public class PurchaseOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false, updatable = false)
    private Customer customer;

    @Column(name = "total_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 3)
    private CurrencyCode currency;

    @Column(name = "ordered_at", nullable = false)
    private Instant orderedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private long version;

    protected PurchaseOrder() {
    }

    public PurchaseOrder(Customer customer, BigDecimal totalAmount, CurrencyCode currency, Instant orderedAt) {
        this.customer = customer;
        this.totalAmount = totalAmount.setScale(2, RoundingMode.UNNECESSARY);
        this.currency = currency;
        this.orderedAt = orderedAt.truncatedTo(ChronoUnit.MICROS);
        this.status = OrderStatus.PLACED;
    }

    public void update(BigDecimal amount, CurrencyCode currency, Instant orderedAt, OrderStatus nextStatus) {
        var normalizedAmount = amount.setScale(2, RoundingMode.UNNECESSARY);
        var normalizedDate = orderedAt.truncatedTo(ChronoUnit.MICROS);
        boolean detailsChanged = totalAmount.compareTo(normalizedAmount) != 0
                || this.currency != currency || !this.orderedAt.equals(normalizedDate);
        if (!status.canTransitionTo(nextStatus) || (status != OrderStatus.PLACED && detailsChanged)) {
            throw new InvalidOrderChangeException();
        }
        this.totalAmount = normalizedAmount;
        this.currency = currency;
        this.orderedAt = normalizedDate;
        this.status = nextStatus;
    }

    @PrePersist
    private void initializeTimestamps() {
        createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        updatedAt = createdAt;
    }

    @PreUpdate
    private void updateTimestamp() {
        updatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public UUID getId() { return id; }
    public Customer getCustomer() { return customer; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public CurrencyCode getCurrency() { return currency; }
    public Instant getOrderedAt() { return orderedAt; }
    public OrderStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}

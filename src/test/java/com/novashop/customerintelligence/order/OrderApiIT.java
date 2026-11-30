package com.novashop.customerintelligence.order;

import com.novashop.customerintelligence.customer.dto.CustomerRequest;
import com.novashop.customerintelligence.customer.dto.CustomerResponse;
import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.order.domain.OrderStatus;
import com.novashop.customerintelligence.order.domain.PurchaseOrder;
import com.novashop.customerintelligence.order.dto.CreateOrderRequest;
import com.novashop.customerintelligence.order.dto.OrderPageResponse;
import com.novashop.customerintelligence.order.dto.OrderResponse;
import com.novashop.customerintelligence.order.dto.UpdateOrderRequest;
import com.novashop.customerintelligence.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import com.novashop.customerintelligence.PostgresIntegrationTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderApiIT extends PostgresIntegrationTest {
    private static final String BASE = "/api/v1/orders";
    private static final Instant ORDERED_AT = Instant.parse("2026-01-01T00:00:00Z");
    @Autowired
    private TestRestTemplate http;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private OrderRepository repository;
    @Autowired
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void clearDedicatedTestDatabase() {
        jdbc.update("DELETE FROM orders");
        jdbc.update("DELETE FROM customers");
    }

    @Test
    void completesPersistsRefundsAndDeletesOrder() {
        var customer = customer("ada@example.test");
        var order = create(customer.id(), CurrencyCode.PLN, "123.45");
        assertThat(order.status()).isEqualTo(OrderStatus.PLACED);
        assertThat(order.totalAmount()).isEqualByComparingTo("123.45");
        assertThat(http.getForObject(BASE + "/" + order.id(), OrderResponse.class)).isEqualTo(order);
        assertThat(jdbc.queryForObject("SELECT total_amount FROM orders WHERE id = ?", BigDecimal.class, order.id()))
                .isEqualByComparingTo("123.45");
        var completed = update(order, OrderStatus.COMPLETED);
        assertThat(completed.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(completed.getBody().customerId()).isEqualTo(customer.id());
        assertThat(completed.getBody().createdAt()).isEqualTo(order.createdAt());
        assertThat(rejectedUpdate(order, OrderStatus.CANCELLED).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(update(order, OrderStatus.COMPLETED).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(update(order, OrderStatus.REFUNDED).getBody().status()).isEqualTo(OrderStatus.REFUNDED);
        assertThat(rejectedUpdate(order, OrderStatus.COMPLETED).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(http.exchange(BASE + "/" + order.id(), HttpMethod.DELETE, HttpEntity.EMPTY, Void.class).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(http.getForEntity(BASE + "/" + order.id(), ProblemDetail.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(http.exchange("/api/v1/customers/" + customer.id(), HttpMethod.DELETE, HttpEntity.EMPTY, Void.class).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    void protectsCustomerFromDeletionWhileOrdersExist() {
        var customer = customer("ada@example.test");
        create(customer.id(), CurrencyCode.EUR, "0.10");
        var response = http.exchange("/api/v1/customers/" + customer.id(), HttpMethod.DELETE, HttpEntity.EMPTY, ProblemDetail.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().getProperties()).containsEntry("code", "CUSTOMER_HAS_ORDERS");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM customers", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM orders", Long.class)).isEqualTo(1);
    }

    @Test
    void separatesCurrenciesAndFiltersCustomerPages() {
        var first = customer("first@example.test");
        var second = customer("second@example.test");
        create(first.id(), CurrencyCode.PLN, "999999999999.99");
        create(first.id(), CurrencyCode.EUR, "0.01");
        create(second.id(), CurrencyCode.TRY, "10.00");
        var all = http.getForObject(BASE, OrderPageResponse.class);
        assertThat(all.totalElements()).isEqualTo(3);
        var filtered = http.getForObject(BASE + "?customerId=" + first.id() + "&size=1", OrderPageResponse.class);
        assertThat(filtered.totalElements()).isEqualTo(2);
        assertThat(filtered.content()).hasSize(1).allMatch(order -> order.customerId().equals(first.id()));
        var next = http.getForObject(BASE + "?customerId=" + first.id() + "&size=1&page=1", OrderPageResponse.class);
        assertThat(next.content()).doesNotContainAnyElementsOf(filtered.content());
        assertThat(http.getForObject(BASE + "?customerId=" + UUID.randomUUID(), OrderPageResponse.class).content()).isEmpty();
        assertThat(http.getForEntity(BASE + "?size=101", ProblemDetail.class).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void validatesForeignKeyAndMigrationAtDatabaseLevel() {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM flyway_schema_history WHERE version = '2' AND success", Integer.class))
                .isEqualTo(1);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO orders(id,customer_id,total_amount,currency,ordered_at,status) VALUES (?,?,?,?,?,?)",
                UUID.randomUUID(), UUID.randomUUID(), new BigDecimal("1.00"), "PLN", java.sql.Timestamp.from(ORDERED_AT), "PLACED"))
                .isInstanceOf(DataIntegrityViolationException.class);
        var response = http.postForEntity(BASE, new CreateOrderRequest(UUID.randomUUID(), new BigDecimal("1.00"), CurrencyCode.PLN, ORDERED_AT), ProblemDetail.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void returns404ForMissingOrderOnGetUpdateAndDelete() {
        var path = BASE + "/" + UUID.randomUUID();
        assertThat(http.getForEntity(path, ProblemDetail.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(http.exchange(path, HttpMethod.PUT,
                new HttpEntity<>(new UpdateOrderRequest(new BigDecimal("1.00"), CurrencyCode.PLN, ORDERED_AT, OrderStatus.PLACED)), ProblemDetail.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(http.exchange(path, HttpMethod.DELETE, HttpEntity.EMPTY, ProblemDetail.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void optimisticLockingPreventsStaleStatusOverwrite() {
        var customer = customer("ada@example.test");
        var order = create(customer.id(), CurrencyCode.PLN, "10.00");
        var transaction = new TransactionTemplate(transactionManager);
        PurchaseOrder stale = transaction.execute(status -> repository.findById(order.id()).orElseThrow());
        assertThat(update(order, OrderStatus.COMPLETED).getStatusCode()).isEqualTo(HttpStatus.OK);
        stale.update(stale.getTotalAmount(), stale.getCurrency(), stale.getOrderedAt(), OrderStatus.CANCELLED);
        assertThatThrownBy(() -> transaction.execute(status -> repository.saveAndFlush(stale)))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
        assertThat(http.getForObject(BASE + "/" + order.id(), OrderResponse.class).status()).isEqualTo(OrderStatus.COMPLETED);
    }

    private CustomerResponse customer(String email) {
        var response = http.postForEntity("/api/v1/customers", new CustomerRequest("Demo", "Customer", email), CustomerResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody();
    }

    private OrderResponse create(UUID customerId, CurrencyCode currency, String amount) {
        var response = http.postForEntity(BASE, new CreateOrderRequest(customerId, new BigDecimal(amount), currency, ORDERED_AT), OrderResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getHeaders().getLocation().getPath()).isEqualTo(BASE + "/" + response.getBody().id());
        return response.getBody();
    }

    private org.springframework.http.ResponseEntity<ProblemDetail> rejectedUpdate(OrderResponse order, OrderStatus status) {
        return http.exchange(BASE + "/" + order.id(), HttpMethod.PUT,
                new HttpEntity<>(new UpdateOrderRequest(order.totalAmount(), order.currency(), order.orderedAt(), status)), ProblemDetail.class);
    }
    private org.springframework.http.ResponseEntity<OrderResponse> update(OrderResponse order, OrderStatus status) {
        return http.exchange(BASE + "/" + order.id(), HttpMethod.PUT,
                new HttpEntity<>(new UpdateOrderRequest(order.totalAmount(), order.currency(), order.orderedAt(), status)), OrderResponse.class);
    }
}

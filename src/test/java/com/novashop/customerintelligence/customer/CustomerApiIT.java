package com.novashop.customerintelligence.customer;

import com.novashop.customerintelligence.customer.dto.CustomerPageResponse;
import com.novashop.customerintelligence.customer.dto.CustomerRequest;
import com.novashop.customerintelligence.customer.dto.CustomerResponse;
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

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CustomerApiIT extends PostgresIntegrationTest {
    private static final String BASE = "/api/v1/customers";
    @Autowired
    private TestRestTemplate http;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void clearDedicatedTestDatabase() {
        jdbc.update("DELETE FROM orders" );
        jdbc.update("DELETE FROM customers");
    }

    @Test
    void migratesSchemaAndUsesFreshPostgresql17Installation() {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM flyway_schema_history WHERE version = '1' AND success", Integer.class))
                .isEqualTo(1);
        assertThat(jdbc.queryForObject("SHOW server_version", String.class)).startsWith("17.");
    }

    @Test
    void createsReadsUpdatesAndDeletesPersistedCustomer() {
        var created = http.postForEntity(BASE, new CustomerRequest(" Ada ", " Lovelace ", " ADA@EXAMPLE.TEST "), CustomerResponse.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        var customer = created.getBody();
        assertThat(customer).isNotNull();
        assertThat(customer.id()).isNotNull();
        assertThat(customer.firstName()).isEqualTo("Ada");
        assertThat(customer.email()).isEqualTo("ada@example.test");
        assertThat(customer.createdAt()).isBeforeOrEqualTo(Instant.now());
        assertThat(created.getHeaders().getLocation().getPath()).isEqualTo(BASE + "/" + customer.id());

        var fetched = http.getForEntity(BASE + "/" + customer.id(), CustomerResponse.class);
        assertThat(fetched.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(fetched.getBody()).isEqualTo(customer);
        assertThat(jdbc.queryForObject("SELECT email FROM customers WHERE id = ?", String.class, customer.id()))
                .isEqualTo("ada@example.test");

        var updated = http.exchange(BASE + "/" + customer.id(), HttpMethod.PUT,
                new HttpEntity<>(new CustomerRequest("Grace", "Hopper", "grace@example.test")), CustomerResponse.class);
        assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(updated.getBody().id()).isEqualTo(customer.id());
        assertThat(updated.getBody().createdAt()).isEqualTo(customer.createdAt());
        assertThat(updated.getBody().updatedAt()).isAfterOrEqualTo(customer.updatedAt());
        assertThat(updated.getBody().email()).isEqualTo("grace@example.test");

        var deleted = http.exchange(BASE + "/" + customer.id(), HttpMethod.DELETE, HttpEntity.EMPTY, Void.class);
        assertThat(deleted.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM customers", Long.class)).isZero();
        assertThat(http.getForEntity(BASE + "/" + customer.id(), ProblemDetail.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void preventsNormalizedDuplicateOnCreateAndConflictingUpdate() {
        var first = create("ada@example.test");
        var second = create("grace@example.test");
        var duplicate = http.postForEntity(BASE, new CustomerRequest("Ada", "Test", " ADA@EXAMPLE.TEST "), ProblemDetail.class);
        assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(duplicate.getBody().getProperties()).containsEntry("code", "DUPLICATE_EMAIL");
        var conflict = http.exchange(BASE + "/" + second.id(), HttpMethod.PUT,
                new HttpEntity<>(new CustomerRequest("Grace", "Test", first.email())), ProblemDetail.class);
        assertThat(conflict.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(jdbc.queryForObject("SELECT email FROM customers WHERE id = ?", String.class, second.id()))
                .isEqualTo("grace@example.test");
        var same = http.exchange(BASE + "/" + first.id(), HttpMethod.PUT,
                new HttpEntity<>(new CustomerRequest("Ada", "Updated", first.email())), CustomerResponse.class);
        assertThat(same.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void databaseRejectsCaseInsensitiveDuplicateWithoutServicePrecheck() {
        create("ada@example.test");
        assertThatThrownBy(() -> jdbc.update("INSERT INTO customers(id, first_name, last_name, email) VALUES (?, ?, ?, ?)",
                UUID.randomUUID(), "Ada", "Test", "ADA@EXAMPLE.TEST"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM customers", Long.class)).isEqualTo(1);
    }

    @Test
    void listsStablePagesAndRejectsPaginationOutsideBounds() {
        create("one@example.test");
        create("two@example.test");
        create("three@example.test");
        var first = http.getForObject(BASE + "?page=0&size=2", CustomerPageResponse.class);
        var second = http.getForObject(BASE + "?page=1&size=2", CustomerPageResponse.class);
        assertThat(first.content()).hasSize(2);
        assertThat(second.content()).hasSize(1);
        assertThat(first.totalElements()).isEqualTo(3);
        assertThat(first.totalPages()).isEqualTo(2);
        assertThat(first.content()).doesNotContainAnyElementsOf(second.content());
        assertThat(http.getForObject(BASE + "?page=0&size=2", CustomerPageResponse.class)).isEqualTo(first);
        assertThat(http.getForObject(BASE, CustomerPageResponse.class).size()).isEqualTo(20);
        assertThat(http.getForObject(BASE + "?size=100", CustomerPageResponse.class).size()).isEqualTo(100);
        for (var query : new String[]{"?page=-1", "?size=0", "?size=101"}) {
            assertThat(http.getForEntity(BASE + query, ProblemDetail.class).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        }
        assertThat(http.getForObject(BASE + "?page=10", CustomerPageResponse.class).content()).isEmpty();
    }

    @Test
    void returns404ForMissingCustomerOnGetPutAndDelete() {
        var path = BASE + "/" + UUID.randomUUID();
        assertThat(http.getForEntity(path, ProblemDetail.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(http.exchange(path, HttpMethod.PUT,
                new HttpEntity<>(new CustomerRequest("Ada", "Test", "ada@example.test")), ProblemDetail.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(http.exchange(path, HttpMethod.DELETE, HttpEntity.EMPTY, ProblemDetail.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    private CustomerResponse create(String email) {
        var response = http.postForEntity(BASE, new CustomerRequest("Demo", "Customer", email), CustomerResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody();
    }
}

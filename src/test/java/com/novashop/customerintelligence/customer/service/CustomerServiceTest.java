package com.novashop.customerintelligence.customer.service;

import com.novashop.customerintelligence.customer.domain.Customer;
import com.novashop.customerintelligence.customer.dto.CustomerRequest;
import com.novashop.customerintelligence.customer.repository.CustomerRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {
    @Mock
    private CustomerRepository repository;
    @InjectMocks
    private CustomerService service;

    @Test
    void refusesExistingEmailBeforeSaving() {
        var request = new CustomerRequest("Ada", "Lovelace", "ada@example.test");
        when(repository.existsByEmailIgnoreCase(request.email())).thenReturn(true);
        assertThatThrownBy(() -> service.create(request)).isInstanceOf(DuplicateEmailException.class);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void translatesDatabaseEmailConflictWhenPrecheckLosesARace() {
        var request = new CustomerRequest("Ada", "Lovelace", "ada@example.test");
        var constraint = new ConstraintViolationException("Unique constraint violation",
                new SQLException("Unique constraint violation", "23505"), "uk_customers_email");
        when(repository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("Conflict", constraint));
        assertThatThrownBy(() -> service.create(request)).isInstanceOf(DuplicateEmailException.class);
    }

    @Test
    void doesNotMislabelOtherIntegrityFailuresAsDuplicateEmails() {
        var failure = new DataIntegrityViolationException("Different constraint");
        when(repository.saveAndFlush(any())).thenThrow(failure);
        assertThatThrownBy(() -> service.create(new CustomerRequest("Ada", "Lovelace", "ada@example.test")))
                .isSameAs(failure);
    }

    @Test
    void refusesConflictingUpdateWithoutMutatingCustomer() {
        var id = UUID.randomUUID();
        var customer = new Customer("Ada", "Lovelace", "ada@example.test");
        when(repository.findById(id)).thenReturn(Optional.of(customer));
        when(repository.existsByEmailIgnoreCaseAndIdNot("grace@example.test", id)).thenReturn(true);
        assertThatThrownBy(() -> service.update(id,
                new CustomerRequest("Grace", "Hopper", "grace@example.test")))
                .isInstanceOf(DuplicateEmailException.class);
        assertThat(customer.getEmail()).isEqualTo("ada@example.test");
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void missingCustomerCannotBeReadUpdatedOrDeleted() {
        var id = UUID.randomUUID();
        assertThatThrownBy(() -> service.get(id)).isInstanceOf(CustomerNotFoundException.class);
        assertThatThrownBy(() -> service.update(id, new CustomerRequest("Ada", "Lovelace", "ada@example.test")))
                .isInstanceOf(CustomerNotFoundException.class);
        assertThatThrownBy(() -> service.delete(id)).isInstanceOf(CustomerNotFoundException.class);
        verify(repository, never()).delete(any());
    }

    @ParameterizedTest
    @CsvSource({"-1,20", "0,0", "0,101"})
    void rejectsInvalidPaginationBeforeQuerying(int page, int size) {
        assertThatThrownBy(() -> service.list(page, size)).isInstanceOf(InvalidPaginationException.class);
        verifyNoInteractions(repository);
    }
}

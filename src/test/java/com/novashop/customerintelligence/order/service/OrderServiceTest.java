package com.novashop.customerintelligence.order.service;

import com.novashop.customerintelligence.customer.repository.CustomerRepository;
import com.novashop.customerintelligence.customer.service.CustomerNotFoundException;
import com.novashop.customerintelligence.customer.service.InvalidPaginationException;
import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.order.dto.CreateOrderRequest;
import com.novashop.customerintelligence.order.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    @Mock
    private OrderRepository repository;
    @Mock
    private CustomerRepository customerRepository;
    @InjectMocks
    private OrderService service;

    @Test
    void cannotCreateOrderForMissingCustomer() {
        var request = new CreateOrderRequest(UUID.randomUUID(), new BigDecimal("10.00"),
                CurrencyCode.PLN, Instant.parse("2026-01-01T00:00:00Z"));
        assertThatThrownBy(() -> service.create(request)).isInstanceOf(CustomerNotFoundException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void missingOrderCannotBeReadOrDeleted() {
        var id = UUID.randomUUID();
        assertThatThrownBy(() -> service.get(id)).isInstanceOf(OrderNotFoundException.class);
        assertThatThrownBy(() -> service.delete(id)).isInstanceOf(OrderNotFoundException.class);
        verify(repository, never()).delete(any());
    }

    @ParameterizedTest
    @CsvSource({"-1,20", "0,0", "0,101"})
    void rejectsInvalidPagination(int page, int size) {
        assertThatThrownBy(() -> service.list(null, page, size)).isInstanceOf(InvalidPaginationException.class);
        verifyNoInteractions(repository);
    }
}

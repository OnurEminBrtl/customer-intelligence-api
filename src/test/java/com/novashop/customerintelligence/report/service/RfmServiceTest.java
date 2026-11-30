package com.novashop.customerintelligence.report.service;

import com.novashop.customerintelligence.customer.service.InvalidPaginationException;
import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.report.dto.CustomerRfmResponse;
import com.novashop.customerintelligence.report.repository.RfmAggregate;
import com.novashop.customerintelligence.report.repository.RfmRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RfmServiceTest {
    @Mock
    private RfmRepository repository;
    @InjectMocks
    private RfmService service;

    @Test
    void buildsInclusiveUtcCalendarWindowAcrossLeapDay() {
        var reference = LocalDate.of(2024, 3, 1);
        var row = mock(RfmAggregate.class);
        var id = UUID.randomUUID();
        when(row.getCustomerId()).thenReturn(id);
        when(row.getRecencyDays()).thenReturn(1);
        when(row.getFrequency()).thenReturn(2L);
        when(row.getMonetary()).thenReturn(new BigDecimal("0.30"));
        when(repository.aggregate(eq(reference), eq("EUR"), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(row), PageRequest.of(0, 20), 1));

        var result = service.report(reference, CurrencyCode.EUR, 3, 0, 20);

        assertThat(result.windowStart()).isEqualTo(Instant.parse("2024-02-28T00:00:00Z"));
        assertThat(result.windowEndExclusive()).isEqualTo(Instant.parse("2024-03-02T00:00:00Z"));
        assertThat(result.content()).containsExactly(new CustomerRfmResponse(id, 1, 2, new BigDecimal("0.30")));
        verify(repository).aggregate(reference, "EUR", result.windowStart(), result.windowEndExclusive(), PageRequest.of(0, 20));
    }

    @Test
    void preservesNullRecencyForNoEligiblePurchases() {
        var row = mock(RfmAggregate.class);
        var id = UUID.randomUUID();
        when(row.getCustomerId()).thenReturn(id);
        when(row.getRecencyDays()).thenReturn(null);
        when(row.getMonetary()).thenReturn(new BigDecimal("0.00"));
        when(repository.aggregate(any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(row)));
        var result = service.report(LocalDate.of(2026, 1, 10), CurrencyCode.PLN, 365, 0, 20);
        assertThat(result.content()).containsExactly(new CustomerRfmResponse(id, null, 0, new BigDecimal("0.00")));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 3661})
    void rejectsInvalidWindowBeforeQuery(int days) {
        assertThatThrownBy(() -> service.report(LocalDate.of(2026, 1, 10), CurrencyCode.PLN, days, 0, 20))
                .isInstanceOf(InvalidRfmRequestException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void rejectsFutureOrMissingDateCurrencyAndUnsupportedDateRange() {
        assertThatThrownBy(() -> service.report(LocalDate.now(ZoneOffset.UTC).plusDays(1), CurrencyCode.PLN, 365, 0, 20))
                .isInstanceOf(InvalidRfmRequestException.class);
        assertThatThrownBy(() -> service.report(null, CurrencyCode.PLN, 365, 0, 20))
                .isInstanceOf(InvalidRfmRequestException.class);
        assertThatThrownBy(() -> service.report(LocalDate.of(2026, 1, 10), null, 365, 0, 20))
                .isInstanceOf(InvalidRfmRequestException.class);
        assertThatThrownBy(() -> service.report(LocalDate.of(1, 1, 1), CurrencyCode.PLN, 365, 0, 20))
                .isInstanceOf(InvalidRfmRequestException.class);
        assertThatThrownBy(() -> service.report(LocalDate.MIN, CurrencyCode.PLN, 1, 0, 20))
                .isInstanceOf(InvalidRfmRequestException.class);
        verifyNoInteractions(repository);
    }

    @ParameterizedTest
    @CsvSource({"-1,20", "0,0", "0,101"})
    void rejectsInvalidPaginationBeforeQuery(int page, int size) {
        assertThatThrownBy(() -> service.report(LocalDate.of(2026, 1, 10), CurrencyCode.PLN, 365, page, size))
                .isInstanceOf(InvalidPaginationException.class);
        verifyNoInteractions(repository);
    }
}

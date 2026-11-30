package com.novashop.customerintelligence.segmentation.service;

import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.customer.service.InvalidPaginationException;
import com.novashop.customerintelligence.report.service.InvalidRfmRequestException;
import com.novashop.customerintelligence.segmentation.domain.Segment;
import com.novashop.customerintelligence.segmentation.repository.SegmentationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SegmentationServiceTest {
    private static final LocalDate DATE = LocalDate.of(2026, 6, 30);
    @Mock
    private SegmentationRepository repository;
    @InjectMocks
    private SegmentationService service;

    @Test
    void validatesWindowOnEveryEntryPointBeforeQuerying() {
        assertThatThrownBy(() -> service.list(DATE, CurrencyCode.PLN, 0, null, 0, 20)).isInstanceOf(InvalidRfmRequestException.class);
        assertThatThrownBy(() -> service.summary(DATE, CurrencyCode.PLN, 0, null)).isInstanceOf(InvalidRfmRequestException.class);
        assertThatThrownBy(() -> service.export(DATE, CurrencyCode.PLN, 0, null)).isInstanceOf(InvalidRfmRequestException.class);
        assertThatThrownBy(() -> service.list(DATE, CurrencyCode.PLN, 365, null, -1, 20)).isInstanceOf(InvalidPaginationException.class);
        assertThatThrownBy(() -> service.list(DATE, CurrencyCode.PLN, 365, null, 0, 101)).isInstanceOf(InvalidPaginationException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void emptySummaryHasZeroTotalsAndAllFiveSegments() {
        when(repository.summarize(any(), any(), any(), any(), any())).thenReturn(List.of());
        var summary = service.summary(DATE, CurrencyCode.PLN, 365, Segment.VIP);
        assertThat(summary.customerCount()).isZero();
        assertThat(summary.eligibleOrderCount()).isZero();
        assertThat(summary.monetary()).isZero();
        assertThat(summary.segmentFilter()).isEqualTo(Segment.VIP);
        assertThat(summary.segments()).hasSize(5).allMatch(row -> row.customerCount() == 0 && row.monetary().signum() == 0);
    }

    @Test
    void rejectsOversizedExportBeforeMappingOrEmittingPartialCsv() {
        when(repository.exportRows(any(), any(), any(), any(), any(), any()))
                .thenReturn(Collections.nCopies(10001, null));
        assertThatThrownBy(() -> service.export(DATE, CurrencyCode.PLN, 365, null))
                .isInstanceOf(ExportLimitExceededException.class);
    }

    @Test
    void emptyExportIsAHeaderOnlyFile() {
        when(repository.exportRows(any(), any(), any(), any(), any(), any())).thenReturn(List.of());
        var csv = new String(service.export(DATE, CurrencyCode.PLN, 365, null), StandardCharsets.UTF_8);
        assertThat(csv.lines().count()).isEqualTo(1);
        assertThat(csv).contains("\"customer_id\"", "\"segment\"", "\"policy_version\"").endsWith("\r\n");
        assertThat(csv).doesNotContain("email", "first_name", "last_name");
    }
}

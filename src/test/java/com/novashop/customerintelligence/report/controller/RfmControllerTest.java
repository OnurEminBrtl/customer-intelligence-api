package com.novashop.customerintelligence.report.controller;

import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.report.dto.RfmReportResponse;
import com.novashop.customerintelligence.report.service.RfmService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(RfmController.class)
class RfmControllerTest {
    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private RfmService service;

    @Test
    void passesExplicitCurrencyAndDocumentedDefaultsToService() throws Exception {
        var reference = LocalDate.of(2026, 1, 10);
        when(service.report(reference, CurrencyCode.PLN, 365, 0, 20))
                .thenReturn(new RfmReportResponse(reference, 365, CurrencyCode.PLN,
                        Instant.parse("2025-01-11T00:00:00Z"), Instant.parse("2026-01-11T00:00:00Z"),
                        List.of(), 0, 20, 0, 0));
        mvc.perform(get("/api/v1/reports/rfm?referenceDate=2026-01-10&currency=PLN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currency").value("PLN"))
                .andExpect(jsonPath("$.lookbackDays").value(365))
                .andExpect(jsonPath("$.content").isEmpty());
        verify(service).report(reference, CurrencyCode.PLN, 365, 0, 20);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "?currency=PLN", "?referenceDate=2026-01-10",
            "?referenceDate=2026-02-30&currency=PLN", "?referenceDate=invalid&currency=PLN",
            "?referenceDate=2026-01-10&currency=USD", "?referenceDate=2026-01-10&currency=PLN&lookbackDays=abc",
            "?referenceDate=2026-01-10&currency=PLN&page=abc"
    })
    void rejectsMissingOrMalformedParameters(String query) throws Exception {
        mvc.perform(get("/api/v1/reports/rfm" + query)).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}

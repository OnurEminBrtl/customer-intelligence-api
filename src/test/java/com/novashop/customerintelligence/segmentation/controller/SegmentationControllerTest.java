package com.novashop.customerintelligence.segmentation.controller;

import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.segmentation.service.ExportLimitExceededException;
import com.novashop.customerintelligence.segmentation.service.SegmentationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(SegmentationController.class)
class SegmentationControllerTest {
    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private SegmentationService service;

    @Test
    void listUsesExistingRfmAndPaginationDefaults() throws Exception {
        mvc.perform(get("/api/v1/segments?referenceDate=2026-06-30&currency=PLN")).andExpect(status().isOk());
        verify(service).list(LocalDate.of(2026, 6, 30), CurrencyCode.PLN, 365, null, 0, 20);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/segments", "/api/v1/reports/segments", "/api/v1/reports/segments.csv"})
    void rejectsMissingDatesInvalidCurrenciesAndUnknownSegments(String path) throws Exception {
        mvc.perform(get(path + "?currency=PLN")).andExpect(status().isBadRequest());
        mvc.perform(get(path + "?referenceDate=2026-06-30&currency=USD")).andExpect(status().isBadRequest());
        mvc.perform(get(path + "?referenceDate=2026-06-30&currency=PLN&segment=UNKNOWN")).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void exportSetsUtf8AttachmentAndNoStoreHeaders() throws Exception {
        var data = "\"customer_id\"\r\n".getBytes(StandardCharsets.UTF_8);
        when(service.export(LocalDate.of(2026, 6, 30), CurrencyCode.PLN, 365, null)).thenReturn(data);
        mvc.perform(get("/api/v1/reports/segments.csv?referenceDate=2026-06-30&currency=PLN"))
                .andExpect(status().isOk()).andExpect(content().contentType("text/csv;charset=UTF-8"))
                .andExpect(content().bytes(data))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"segments-2026-06-30-PLN.csv\""))
                .andExpect(header().string("Cache-Control", "no-store"));
    }

    @Test
    void oversizedExportReturnsProblemResponseInsteadOfCsv() throws Exception {
        when(service.export(LocalDate.of(2026, 6, 30), CurrencyCode.PLN, 365, null))
                .thenThrow(new ExportLimitExceededException());
        mvc.perform(get("/api/v1/reports/segments.csv?referenceDate=2026-06-30&currency=PLN"))
                .andExpect(status().isBadRequest()).andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("EXPORT_LIMIT_EXCEEDED"));
    }
}

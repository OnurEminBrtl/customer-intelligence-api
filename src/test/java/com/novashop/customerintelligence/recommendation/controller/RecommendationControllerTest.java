package com.novashop.customerintelligence.recommendation.controller;

import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.recommendation.dto.RecommendationResponse;
import com.novashop.customerintelligence.recommendation.service.RecommendationService;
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
@WebMvcTest(RecommendationController.class)
class RecommendationControllerTest {
    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private RecommendationService service;

    @Test
    void returnsPlanningMetadataAndDocumentedDefaults() throws Exception {
        var date = LocalDate.of(2026, 6, 30);
        when(service.recommend(date, CurrencyCode.PLN, 365, null)).thenReturn(new RecommendationResponse(
                date, 365, CurrencyCode.PLN, Instant.parse("2025-07-01T00:00:00Z"),
                Instant.parse("2026-07-01T00:00:00Z"), "rfm-v1", "campaign-v1", null, true, false, List.of()));
        mvc.perform(get("/api/v1/recommendations?referenceDate=2026-06-30&currency=PLN"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.requiresHumanReview").value(true))
                .andExpect(jsonPath("$.automatedSendingEnabled").value(false));
        verify(service).recommend(date, CurrencyCode.PLN, 365, null);
    }

    @ParameterizedTest
    @ValueSource(strings = {"?currency=PLN", "?referenceDate=2026-06-30", "?referenceDate=bad&currency=PLN",
            "?referenceDate=2026-06-30&currency=USD", "?referenceDate=2026-06-30&currency=PLN&segment=UNKNOWN"})
    void rejectsMissingOrMalformedParameters(String query) throws Exception {
        mvc.perform(get("/api/v1/recommendations" + query)).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}

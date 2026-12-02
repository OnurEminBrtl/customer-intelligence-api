package com.novashop.customerintelligence.order.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.novashop.customerintelligence.order.service.OrderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(OrderController.class)
class OrderControllerTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper mapper;
    @MockitoBean
    private OrderService service;

    private Map<String, Object> validBody() {
        return new HashMap<>(Map.of("customerId", UUID.randomUUID().toString(), "totalAmount", "12.30",
                "currency", "PLN", "orderedAt", "2026-01-01T00:00:00Z"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "0.001", "1000000000000.00"})
    void rejectsNonPositiveOrUnrepresentableMoney(String amount) throws Exception {
        var body = validBody();
        body.put("totalAmount", amount);
        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        verifyNoInteractions(service);
    }

    @Test
    void rejectsUnknownCurrencyFutureDateAndMissingFields() throws Exception {
        var body = validBody();
        body.put("currency", "USD");
        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
        body.put("currency", "PLN");
        body.put("orderedAt", "2999-01-01T00:00:00Z");
        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void rejectsCustomerReassignmentAndClientControlledStatusAtCreation() throws Exception {
        var create = validBody();
        create.put("status", "COMPLETED");
        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(create)))
                .andExpect(status().isBadRequest());
        var update = validBody();
        update.put("status", "PLACED");
        mvc.perform(put("/api/v1/orders/" + UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(update)))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void reportsConcurrentOrderModificationAsConflict() throws Exception {
        when(service.update(any(), any())).thenThrow(new ObjectOptimisticLockingFailureException("PurchaseOrder", UUID.randomUUID()));
        var body = validBody();
        body.remove("customerId");
        body.put("status", "COMPLETED");
        mvc.perform(put("/api/v1/orders/" + UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(body)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONCURRENT_MODIFICATION"));
    }
}

package com.novashop.customerintelligence.customer.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.novashop.customerintelligence.customer.dto.CustomerRequest;
import com.novashop.customerintelligence.customer.dto.CustomerResponse;
import com.novashop.customerintelligence.customer.service.CustomerService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(CustomerController.class)
class CustomerControllerTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper mapper;
    @MockitoBean
    private CustomerService service;

    @Test
    void normalizesInputBeforePassingItToService() throws Exception {
        var id = UUID.randomUUID();
        var now = Instant.parse("2026-01-01T00:00:00Z");
        when(service.create(any())).thenReturn(new CustomerResponse(id, "Ipek", "Test", "ipek@example.test", now, now));
        mvc.perform(post("/api/v1/customers").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("firstName", " Ipek ", "lastName", " Test ",
                                "email", " IPEK@EXAMPLE.TEST "))))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/customers/" + id));
        verify(service).create(new CustomerRequest("Ipek", "Test", "ipek@example.test"));
    }

    static Stream<Map<String, String>> invalidCustomers() {
        return Stream.of(
                Map.of("firstName", " ", "lastName", "Test", "email", "ada@example.test"),
                Map.of("firstName", "Ada", "lastName", " ", "email", "ada@example.test"),
                Map.of("firstName", "Ada", "lastName", "Test", "email", "bad-email"),
                Map.of("firstName", "Ada", "lastName", "Test", "email", " "),
                Map.of("firstName", "x".repeat(101), "lastName", "Test", "email", "ada@example.test"),
                Map.of("firstName", "Ada", "lastName", "x".repeat(101), "email", "ada@example.test"),
                Map.of("firstName", "Ada", "lastName", "Test", "email", "a".repeat(250) + "@example.test"),
                Map.of("lastName", "Test", "email", "ada@example.test"));
    }

    @ParameterizedTest
    @MethodSource("invalidCustomers")
    void rejectsInvalidFieldsWithoutCallingService(Map<String, String> body) throws Exception {
        var result = mvc.perform(post("/api/v1/customers").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andReturn();
        assertThat(result.getResponse().getContentAsString()).doesNotContain("ada@example.test", "bad-email");
        verifyNoInteractions(service);
    }

    @Test
    void refusesClientControlledAuditFields() throws Exception {
        mvc.perform(post("/api/v1/customers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Ada\",\"lastName\":\"Test\",\"email\":\"ada@example.test\",\"id\":\"client-id\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void rejectsMalformedJsonAndIdsAndPaginationTypes() throws Exception {
        mvc.perform(post("/api/v1/customers").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/customers/not-a-uuid")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/customers?page=abc")).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void preservesUnsupportedMethodAndMediaTypeStatusCodes() throws Exception {
        mvc.perform(patch("/api/v1/customers/" + UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isMethodNotAllowed());
        mvc.perform(post("/api/v1/customers").contentType(MediaType.TEXT_PLAIN).content("test"))
                .andExpect(status().isUnsupportedMediaType());
    }
}

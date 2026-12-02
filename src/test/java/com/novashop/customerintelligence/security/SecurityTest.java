package com.novashop.customerintelligence.security;
import com.novashop.customerintelligence.campaign.controller.CampaignController;
import com.novashop.customerintelligence.campaign.service.CampaignService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@WebMvcTest(controllers={AuthController.class,CampaignController.class},properties={
        "marketflow.auth.admin-password=test-only-admin-password","marketflow.auth.reader-password=test-only-reader-password"})
@Import(SecurityConfig.class)
class SecurityTest {
    @Autowired MockMvc mvc;
    @MockitoBean CampaignService campaigns;
    @Test void anonymousCannotReadApiAndCsrfIsPublic() throws Exception {
        mvc.perform(get("/api/v1/campaigns")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
        mvc.perform(get("/api/v1/customers")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/csrf")).andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty());
    }
    @Test void loginRequiresCsrfAndAcceptsOnlyConfiguredCredentials() throws Exception {
        mvc.perform(post("/api/v1/auth/login").param("username","admin").param("password","test-only-admin-password"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/auth/login").with(csrf()).param("username","admin").param("password","wrong"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/login").with(csrf()).param("username","admin").param("password","test-only-admin-password"))
                .andExpect(status().isNoContent());
    }
    @Test @WithMockUser(roles="READER") void readerCanReadButCannotWriteEvenWithCsrf() throws Exception {
        mvc.perform(get("/api/v1/campaigns")).andExpect(status().isOk());
        mvc.perform(post("/api/v1/campaigns").with(csrf()).contentType("application/json").content("{\"lookbackDays\":365}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/customers/00000000-0000-0000-0000-000000000001").with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/auth/me")).andExpect(jsonPath("$.roles[0]").value("READER"));
    }
    @Test @WithMockUser(roles="ADMIN") void adminWritesRequireCsrfAndValidatedInput() throws Exception {
        mvc.perform(post("/api/v1/campaigns").contentType("application/json").content("{\"lookbackDays\":365}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/campaigns").with(csrf()).contentType("application/json").content("{\"lookbackDays\":365}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mvc.perform(post("/api/v1/auth/logout").with(csrf())).andExpect(status().isNoContent());
    }
}

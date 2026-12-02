package com.novashop.customerintelligence;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "marketflow.auth.admin-password=test-only-admin-password",
        "marketflow.auth.reader-password=test-only-reader-password",
        "spring.datasource.hikari.maximum-pool-size=4",
        "spring.datasource.hikari.minimum-idle=2",
        "spring.datasource.hikari.connection-timeout=60000",
        "spring.datasource.hikari.validation-timeout=30000"
})
public abstract class PostgresIntegrationTest {
    @org.springframework.beans.factory.annotation.Autowired
    private org.springframework.boot.test.web.client.TestRestTemplate sharedHttp;
    @org.springframework.boot.test.web.server.LocalServerPort
    protected int port;

    @org.junit.jupiter.api.BeforeEach
    void authenticateExistingApiScenarios() {
        // Exercise the real session and CSRF filters; do not disable security in PostgreSQL tests.
        var client = new org.springframework.web.client.RestTemplate();
        var base = "http://127.0.0.1:" + port + "/api/v1/auth/";
        var csrf = client.getForEntity(base + "csrf", java.util.Map.class);
        var cookie = csrf.getHeaders().getFirst("Set-Cookie").split(";",2)[0];
        var headers = new org.springframework.http.HttpHeaders();
        headers.add("Cookie", cookie);
        headers.add((String)csrf.getBody().get("headerName"),(String)csrf.getBody().get("token"));
        headers.setContentType(org.springframework.http.MediaType.APPLICATION_FORM_URLENCODED);
        var form = new org.springframework.util.LinkedMultiValueMap<String,String>();
        form.add("username","admin"); form.add("password","test-only-admin-password");
        var login = client.postForEntity(base + "login", new org.springframework.http.HttpEntity<>(form,headers),String.class);
        var rotated = login.getHeaders().getFirst("Set-Cookie");
        if(rotated != null) cookie = rotated.split(";",2)[0];
        var cookieHeaders = new org.springframework.http.HttpHeaders(); cookieHeaders.add("Cookie",cookie);
        var token = client.exchange(base+"csrf",org.springframework.http.HttpMethod.GET,
                new org.springframework.http.HttpEntity<>(cookieHeaders),java.util.Map.class).getBody();
        final var sessionCookie=cookie;
        sharedHttp.getRestTemplate().setInterceptors(java.util.List.of((request,body,execution)->{
            request.getHeaders().set("Cookie",sessionCookie);
            request.getHeaders().set((String)token.get("headerName"),(String)token.get("token"));
            return execution.execute(request,body);
        }));
    }
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        var url = System.getenv("TEST_DB_URL");
        if (url == null || !url.matches("jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/novashop_test")) {
            throw new IllegalStateException("Use scripts/verify.ps1 for a dedicated local novashop_test database.");
        }
        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.datasource.username", () -> System.getenv("TEST_DB_USERNAME"));
        registry.add("spring.datasource.password", () -> System.getenv("TEST_DB_PASSWORD"));
    }
}
